package com.drehverschluss.flaskborne.compat;

import com.drehverschluss.flaskborne.Constants;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.reflect.Field;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import net.minecraft.world.entity.player.Player;
import net.neoforged.fml.ModList;

/**
 * Which mana pools other mods join, so that a sip never fills the same pool twice. Reflection only, no compile dependency, and
 * nothing is touched while the mod is not installed. The switches can change while the game runs, so they are read at every
 * question. What cannot be read counts as joined: rather once too little than twice.
 */
public final class ManaLinks {
    public static final String RUNELESS_BRIDGE = "runelessrpg_bridge";
    private static final String IRONS = "irons_spellbooks";
    private static final String ARS = "ars_nouveau";
    private static final Map<String, String> HOOKS = Map.of(
            IRONS, "com.drehverschluss.runelessrpg_bridge.adapter.irons_spellbooks.IronsHooks",
            ARS, "com.drehverschluss.runelessrpg_bridge.adapter.ars_nouveau.ArsHooks");
    /** Modes of Ars 'n Spells that make one pool of both ("separate" and "disabled" do not). */
    private static final Set<String> ANS_JOINED = Set.of("iss_primary", "ars_primary", "hybrid");

    private static final Map<String, MethodHandle> HANDLES = new ConcurrentHashMap<>();
    private static final Set<String> WARNED = ConcurrentHashMap.newKeySet();

    private ManaLinks() {}

    /** A mod that makes one pool of Iron's and Ars' mana. {@code arsFollows}: Ars' own value follows a write to Iron's. */
    private record Joiner(String modId, Supplier<Boolean> active, boolean arsFollows) {}

    /**
     * Mana Transform is not in this list: it links Iron's with Dragon Survival, not with Ars (checked in 1.0.3). Checked
     * versions: Ars 'n Spells 3.4.2, Ars Mana Bridge 1.0.0, Mana Unifier 2.0.5, Unified Mana 0.12.0.
     */
    private static final List<Joiner> JOINERS = List.of(
            new Joiner("ars_n_spells", ManaLinks::arsNSpellsJoins, true),
            new Joiner("arsmanabridge", () -> true, true),
            new Joiner("manaunifier", () -> true, true),
            new Joiner("unifiedmana", ManaLinks::unifiedManaJoins, false));

    private static Joiner joiner() {
        for (Joiner joiner : JOINERS) {
            if (loaded(joiner.modId()) && joiner.active().get()) {
                return joiner;
            }
        }
        return null;
    }

    /** Is Iron's and Ars' mana one pool through another mod right now? Its mod id, null if not. */
    public static String ironsArsJoiner() {
        Joiner joiner = loaded(IRONS) && loaded(ARS) ? joiner() : null;
        return joiner == null ? null : joiner.modId();
    }

    /** Must Ars' bar be told after a write to Iron's in the joined pool? (Unified Mana has a sync of its own.) */
    public static boolean arsFollowsIrons() {
        Joiner joiner = joiner();
        return joiner != null && joiner.arsFollows();
    }

    /**
     * Has the RunelessRPG Mana Bridge connected this mod's mana to the shared pool for this player ({@code IronsHooks} and
     * {@code ArsHooks.connected})? False without the bridge.
     */
    public static boolean connectedToRuneless(String modId, Player player) {
        if (!loaded(RUNELESS_BRIDGE)) {
            return false;
        }
        return ask(HOOKS.get(modId) + "#connected", () -> (boolean) handle(HOOKS.get(modId), "connected", boolean.class, Player.class)
                .invoke(player));
    }

    /** The same on the server without a player (log line at the start): the state of the bridge's adapter. */
    public static boolean connectedToRuneless(String modId) {
        if (!loaded(RUNELESS_BRIDGE)) {
            return false;
        }
        return ask("runelessrpg_bridge adapters", () -> {
            Object adapter = Class.forName("com.drehverschluss.runelessrpg_bridge.core.Adapters").getMethod("getOrNull", String.class)
                    .invoke(null, modId);
            return adapter != null && (boolean) adapter.getClass().getMethod("isConnectedOnServer").invoke(adapter);
        });
    }

    private static boolean arsNSpellsJoins() {
        String config = "com.otectus.arsnspells.config.AnsConfig";
        return ask("Ars 'n Spells", () -> Boolean.TRUE.equals(configValue(config, "ENABLE_MANA_UNIFICATION"))
                && ANS_JOINED.contains(String.valueOf(configValue(config, "MANA_UNIFICATION_MODE")).trim().toLowerCase(Locale.ROOT)));
    }

    private static boolean unifiedManaJoins() {
        String manager = "com.unifiedmana.integration.IntegrationManager";
        return ask("Unified Mana", () -> (boolean) handle(manager, "isActive", boolean.class, String.class).invoke("irons")
                && (boolean) handle(manager, "isActive", boolean.class, String.class).invoke("ars"));
    }

    private static boolean loaded(String modId) {
        return ModList.get().isLoaded(modId);
    }

    @FunctionalInterface
    private interface Question {
        boolean ask() throws Throwable;
    }

    /** The answer, or true (joined, connected) with one WARN line if it cannot be read. */
    private static boolean ask(String what, Question question) {
        try {
            return question.ask();
        } catch (IllegalStateException e) {
            return true; // its server config is not loaded (no world yet)
        } catch (Throwable t) {
            if (WARNED.add(what)) {
                Constants.LOG.warn("Mana flasks cannot see what {} joins, its mana pools count as joined: {}", what, t.toString());
            }
            return true;
        }
    }

    private static MethodHandle handle(String owner, String name, Class<?> result, Class<?> argument) throws ReflectiveOperationException {
        String id = owner + "#" + name;
        MethodHandle handle = HANDLES.get(id);
        if (handle == null) {
            handle = MethodHandles.publicLookup().findStatic(Class.forName(owner), name, MethodType.methodType(result, argument));
            HANDLES.put(id, handle);
        }
        return handle;
    }

    /** Value of a public static NeoForge config field. */
    private static Object configValue(String owner, String name) throws ReflectiveOperationException {
        Field field = Class.forName(owner).getField(name);
        return ((Supplier<?>) field.get(null)).get();
    }
}
