package com.drehverschluss.flaskborne.compat.raritycore;

import com.drehverschluss.flaskborne.Constants;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.Event;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.ICancellableEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * RarityCore (optional, no compile dependency): the tier RarityCore shows for Flaskborne's items follows their item
 * rarity (component {@code minecraft:rarity}, set by the flask definition): common 1, uncommon 2, rare 3, epic 4 (a rarity
 * added by another mod: its position, at most 7).
 * <p>
 * Why code and not only the data pack rules in {@code data/flaskborne/item_data_matches/}: RarityCore 1211.14.9 loads
 * data pack rules and clears them again right after when it reads its local rules ({@code ItemDataConfigLoader#apply} ->
 * {@code loadLocalConfigs} -> {@code clearAllRules}), and it maps the vanilla rarity only as its last fallback and to other
 * tiers (uncommon 3, rare 4, epic 5); before that its automatic rarity gives every flask tier 1.
 * <p>
 * The listener only replaces RarityCore's own guesses (sources {@code autorarity}, {@code vanilla}, {@code default}).
 * Everything a pack sets itself wins: rules in {@code config/raritycore/} (item data matches, item map, tag rules), the
 * {@code raritycore} custom data on a stack, Apotheosis and Iron's Spells.
 */
public final class RarityCoreCompat {
    private static final String EVENT = "org.yanbwe.raritycore.event.RarityQueryEvent";
    /** RarityCore's own guesses; every other source is a decision of the pack */
    private static final Set<String> GUESSES = Set.of("autorarity", "vanilla", "default");

    private static MethodHandle getStack;
    private static MethodHandle getSource;
    private static MethodHandle setOverridden;
    private static boolean failed;

    private RarityCoreCompat() {}

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void init() {
        try {
            Class<? extends Event> event = (Class<? extends Event>) Class.forName(EVENT);
            MethodHandles.Lookup lookup = MethodHandles.publicLookup();
            getStack = lookup.findVirtual(event, "getItemStack", MethodType.methodType(ItemStack.class));
            getSource = lookup.findVirtual(event, "getSource", MethodType.methodType(String.class));
            setOverridden = lookup.findVirtual(event, "setOverriddenRarity", MethodType.methodType(void.class, int.class));
            NeoForge.EVENT_BUS.addListener(EventPriority.LOW, false, (Class) event, (Consumer<Event>) RarityCoreCompat::onQuery);
            Constants.LOG.info("RarityCore found: Flaskborne's items get the RarityCore tier of their item rarity");
        } catch (Throwable t) {
            Constants.LOG.warn("RarityCore found, but its rarity query could not be hooked; RarityCore keeps its own tiers for flasks", t);
        }
    }

    private static void onQuery(Event e) {
        if (failed) {
            return;
        }
        try {
            ItemStack stack = (ItemStack) getStack.invoke(e);
            if (stack == null || stack.isEmpty()
                    || !Constants.MOD_ID.equals(BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace())) {
                return;
            }
            String source = (String) getSource.invoke(e);
            if (!GUESSES.contains(source)) {
                return;
            }
            setOverridden.invoke(e, Math.min(7, stack.getRarity().ordinal() + 1));
            ((ICancellableEvent) e).setCanceled(true);
        } catch (Throwable t) {
            // never break RarityCore's tooltips: switch off after the first error
            failed = true;
            Constants.LOG.error("RarityCore rarity query failed, Flaskborne leaves RarityCore's tiers alone from now on", t);
        }
    }
}
