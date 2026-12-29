package com.drehverschluss.flaskborne.platform;

import com.drehverschluss.flaskborne.Constants;
import com.drehverschluss.flaskborne.compat.ManaLinks;
import com.drehverschluss.flaskborne.compat.ars.ArsManaBridge;
import com.drehverschluss.flaskborne.compat.irons.IronsManaBridge;
import com.drehverschluss.flaskborne.compat.runelessrpg.RunelessManaBridge;
import com.drehverschluss.flaskborne.flask.FlaskEffects;
import com.drehverschluss.flaskborne.platform.services.IManaBridge;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.fml.ModList;

/**
 * {@link IManaBridge} on NeoForge (concept 11): decides which mana pools a sip fills. Every pool of its own gets the same share
 * of its maximum, a shared pool is filled exactly once. The classes of a mana mod are only touched when it is there.
 *
 * <ul>
 *   <li>one mana mod: its mana,</li>
 *   <li>RunelessRPG Mana Bridge: the shared pool through RunelessRPG, plus Iron's or Ars where the bridge does not connect
 *       them,</li>
 *   <li>a mod that joins Iron's and Ars ({@link ManaLinks}): both are one pool, written through Iron's; if the Mana Bridge
 *       connects one of the two, the other hangs on the shared pool as well (chain with Ars 'n Spells),</li>
 *   <li>several pools: the amount counts in the units of the first one (RunelessRPG, Iron's, Ars).</li>
 * </ul>
 */
public class NeoForgeManaBridge implements IManaBridge {
    private static final String RUNELESS = "runelessrpg";
    private static final String IRONS = "irons_spellbooks";
    private static final String ARS = "ars_nouveau";

    /** The pools of the installed mods, null for a missing one. Created on first use, once for client and server. */
    private static final class Mods {
        static final IManaBridge RUNELESS_POOL = ModList.get().isLoaded(RUNELESS) ? new RunelessManaBridge() : null;
        static final IManaBridge IRONS_POOL = ModList.get().isLoaded(IRONS) ? new IronsManaBridge() : null;
        static final IManaBridge ARS_POOL = ModList.get().isLoaded(ARS) ? new ArsManaBridge() : null;
    }

    private static boolean usable(IManaBridge pool) {
        return pool != null && pool.available();
    }

    /** Mod ids of the pools a sip fills, the first one counts the amount. {@code connected}: tied to RunelessRPG's pool. */
    private static List<String> pools(Predicate<String> connected) {
        List<String> out = new ArrayList<>(3);
        boolean irons = usable(Mods.IRONS_POOL);
        boolean ars = usable(Mods.ARS_POOL);
        boolean joined = Mods.IRONS_POOL != null && Mods.ARS_POOL != null && ManaLinks.ironsArsJoiner() != null;
        if (usable(Mods.RUNELESS_POOL)) {
            out.add(RUNELESS);
            boolean ironsTied = Mods.IRONS_POOL != null && connected.test(IRONS);
            boolean arsTied = Mods.ARS_POOL != null && connected.test(ARS);
            irons &= !ironsTied && !(joined && arsTied);
            ars &= !arsTied && !(joined && ironsTied);
        }
        if (irons) {
            out.add(IRONS);
        }
        if (ars && !(joined && irons)) {
            out.add(ARS);
        }
        return out;
    }

    private static List<String> pools(Player player) {
        return pools(mod -> ManaLinks.connectedToRuneless(mod, player));
    }

    private static IManaBridge pool(String mod) {
        return switch (mod) {
            case RUNELESS -> Mods.RUNELESS_POOL;
            case IRONS -> Mods.IRONS_POOL;
            default -> Mods.ARS_POOL;
        };
    }

    @Override
    public boolean available() {
        return usable(Mods.RUNELESS_POOL) || usable(Mods.IRONS_POOL) || usable(Mods.ARS_POOL);
    }

    @Override
    public void giveMana(ServerPlayer player, double amount) {
        List<String> pools = pools(player);
        if (pools.isEmpty()) {
            return;
        }
        // all shares before the first write: a write may change what the others report
        double reference = pools.size() > 1 ? pool(pools.get(0)).maxMana(player) : Double.NaN;
        double[] amounts = new double[pools.size()];
        amounts[0] = amount;
        for (int i = 1; i < amounts.length; i++) {
            double max = pool(pools.get(i)).maxMana(player);
            amounts[i] = reference > 0 && max > 0 ? amount * (max / reference) : 0;
        }
        for (int i = 0; i < amounts.length; i++) {
            if (amounts[i] > 0) {
                pool(pools.get(i)).giveMana(player, amounts[i]);
            }
        }
        if (pools.contains(IRONS) && !pools.contains(ARS) && usable(Mods.ARS_POOL) && ManaLinks.arsFollowsIrons()) {
            ((ArsManaBridge) Mods.ARS_POOL).syncSoon(player);
        }
    }

    @Override
    public double maxMana(Player player) {
        List<String> pools = pools(player);
        if (pools.isEmpty() || (pools.size() > 1 && player.level().isClientSide())) {
            return Double.NaN;
        }
        return pool(pools.get(0)).maxMana(player);
    }

    /** RunelessRPG shows its mana in other units if the Mana Bridge says so; Iron's and Ars show theirs as it is. */
    @Override
    public double displayFactor() {
        return usable(Mods.RUNELESS_POOL) ? Mods.RUNELESS_POOL.displayFactor() : 1;
    }

    // ------------------------------------------------------------------ the line in the log

    /** Once per server start, after every mod has started: which mana the flasks fill, in one INFO line. */
    public static void logPools() {
        Constants.LOG.info(describe());
    }

    static String describe() {
        List<String> installed = FlaskEffects.MANA_MODS.stream().filter(ModList.get()::isLoaded).toList();
        if (installed.isEmpty()) {
            return "Mana flasks are off: none of the supported mana mods is installed (RunelessRPG, Iron's Spells 'n Spellbooks, "
                    + "Ars Nouveau)";
        }
        List<String> pools = pools(ManaLinks::connectedToRuneless);
        String joiner = ManaLinks.ironsArsJoiner();
        List<String> parts = new ArrayList<>();
        for (String pool : pools) {
            List<String> members = new ArrayList<>(List.of(pool));
            List<String> through = new ArrayList<>();
            if (pool.equals(RUNELESS)) {
                installed.stream().filter(mod -> !pools.contains(mod)
                        && (ManaLinks.connectedToRuneless(mod) || !pools.contains(IRONS) && !pools.contains(ARS))).forEach(members::add);
                if (members.size() > 1) {
                    through.add(ManaLinks.RUNELESS_BRIDGE);
                    if (joiner != null && !(ManaLinks.connectedToRuneless(IRONS) && ManaLinks.connectedToRuneless(ARS))) {
                        through.add(joiner);
                    }
                }
            } else if (joiner != null) {
                members = List.of(IRONS, ARS);
                through.add(joiner);
            }
            parts.add(members.size() == 1 ? name(pool) : "one shared pool of " + list(members) + " (through " + list(through) + ")");
        }
        return "Mana flasks restore: " + String.join(" and ", parts.size() == 3
                ? List.of(parts.get(0) + ", " + parts.get(1), parts.get(2)) : parts)
                + (parts.size() > 1 ? " (separate pools, each gets the same share)" : "");
    }

    private static String name(String modId) {
        return Services.PLATFORM.modName(modId);
    }

    /** "A", "A and B", "A, B and C" (display names). */
    private static String list(List<String> modIds) {
        List<String> names = modIds.stream().map(NeoForgeManaBridge::name).toList();
        int last = names.size() - 1;
        return last < 1 ? String.join("", names) : String.join(", ", names.subList(0, last)) + " and " + names.get(last);
    }
}
