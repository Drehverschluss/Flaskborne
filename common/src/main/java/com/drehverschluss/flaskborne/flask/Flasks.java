package com.drehverschluss.flaskborne.flask;

import com.drehverschluss.flaskborne.platform.Services;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import org.jetbrains.annotations.Nullable;

/**
 * Rules for flask stacks: which definition a stack uses, quality, charges. Charges are always changed on the stack
 * that is there ({@code stack.set}), never by putting a new stack into the slot: Curios/Accessories would treat that
 * as unequip + equip (concept 3.1).
 */
public final class Flasks {
    /**
     * Upper limit of the quality component in percent (a safety cap). How high quality really goes is set by the smithing
     * recipe ({@code flaskborne:flask_quality}, {@code max_quality}, 20 by default).
     */
    public static final int MAX_QUALITY = 100;

    private static Supplier<? extends Item> item = () -> {
        throw new IllegalStateException("Flask item not registered yet");
    };

    private Flasks() {}

    /** Set by the loader module when it registers the item. */
    public static void setItem(Supplier<? extends Item> flaskItem) {
        item = flaskItem;
    }

    public static Item item() {
        return item.get();
    }

    public static boolean isFlask(ItemStack stack) {
        return !stack.isEmpty() && stack.is(item());
    }

    /**
     * A new flask of this definition, with the rarity of the definition if the registries of the running game are known.
     * New flasks are full: without the charges component a flask counts as full.
     */
    public static ItemStack create(ResourceKey<FlaskDefinition> definition) {
        return create(Services.PLATFORM.currentRegistries(), definition);
    }

    /** A new flask of this definition with its rarity ({@link #alignRarity}). */
    public static ItemStack create(@Nullable HolderLookup.Provider registries, ResourceKey<FlaskDefinition> definition) {
        ItemStack stack = new ItemStack(item());
        stack.set(FlaskComponents.FLASK, definition);
        alignRarity(registries, stack);
        return stack;
    }

    /**
     * The rarity a flask stack must have: the one of its valid definition ({@link FlaskDefinition#rarity()}), common
     * without one (no definition, removed, invalid). Null if the registries are not known (nothing can be said then).
     */
    @Nullable
    public static Rarity wantedRarity(@Nullable HolderLookup.Provider registries, ItemStack stack) {
        if (registries == null || !isFlask(stack)) {
            return null;
        }
        FlaskDefinition def = validDefinition(registries, stack);
        return def != null ? def.rarity() : Rarity.COMMON;
    }

    /**
     * Gives the flask the rarity of its definition (component {@code minecraft:rarity}) if it has another one. The
     * definition is the only source: a different rarity on the stack (old flasks, /give, data packs) is overwritten.
     * Always changes the stack that is there ({@code stack.set}), so a flask in a slot is never unequipped (concept 3.1).
     * Returns true if the stack was changed. Does nothing without registries or for other items.
     */
    public static boolean alignRarity(@Nullable HolderLookup.Provider registries, ItemStack stack) {
        Rarity wanted = wantedRarity(registries, stack);
        if (wanted == null || stack.getOrDefault(DataComponents.RARITY, Rarity.COMMON) == wanted) {
            return false;
        }
        stack.set(DataComponents.RARITY, wanted);
        return true;
    }

    @Nullable
    public static ResourceKey<FlaskDefinition> key(ItemStack stack) {
        return stack.get(FlaskComponents.FLASK);
    }

    /** The definition the key points to, valid or not; empty if there is none (removed, not loaded, no registries). */
    public static Optional<FlaskDefinition> lookup(@Nullable HolderLookup.Provider registries,
                                                   @Nullable ResourceKey<FlaskDefinition> key) {
        if (registries == null || key == null) {
            return Optional.empty();
        }
        return registries.lookup(FlaskComponents.REGISTRY).flatMap(r -> r.get(key)).map(Holder::value);
    }

    /** The definition of this flask if it exists and is valid; null = the flask counts as unknown. */
    @Nullable
    public static FlaskDefinition validDefinition(@Nullable HolderLookup.Provider registries, ItemStack stack) {
        if (!isFlask(stack)) {
            return null;
        }
        return lookup(registries, key(stack)).filter(FlaskDefinition::isValid).orElse(null);
    }

    /** Quality in percent, 0 to {@link #MAX_QUALITY}. */
    public static int quality(ItemStack stack) {
        return Mth.clamp(stack.getOrDefault(FlaskComponents.QUALITY, 0), 0, MAX_QUALITY);
    }

    // Highest number of charges, charges per sip, amount, duration: FlaskStats (quality and affixes, concept 9.5).

    /**
     * The maximum the share of this definition refers to, for this player now: 0 if the definition has no share, NaN if
     * the maximum is not known here (for example mana without a mana mod).
     */
    public static double maximum(FlaskDefinition def, Player player) {
        if (!(def.amountPercent() > 0)) {
            return 0;
        }
        FlaskEffect effect = FlaskEffects.get(def.effect());
        return effect == null ? Double.NaN : effect.maximum().of(player);
    }

    /**
     * Current charges, between 0 and the highest number of {@code stats} (quality and affixes, {@link FlaskStats}); missing
     * component = full. 0 for a flask that is not valid.
     */
    public static int charges(ItemStack stack, FlaskStats stats) {
        int max = stats.maxCharges();
        return Mth.clamp(stack.getOrDefault(FlaskComponents.CHARGES, max), 0, max);
    }

    /**
     * Sets the charges on this stack (kept between 0 and the highest number with quality and affixes). Does nothing for an
     * unknown or invalid flask. Returns the new charges or -1 if nothing was changed.
     */
    public static int setCharges(@Nullable HolderLookup.Provider registries, ItemStack stack, int value) {
        FlaskStats stats = FlaskStats.of(registries, stack);
        if (!stats.valid()) {
            return -1;
        }
        int charges = Mth.clamp(value, 0, stats.maxCharges());
        stack.set(FlaskComponents.CHARGES, charges);
        return charges;
    }

    /**
     * Changes the affixes of a flask (or anything else that changes its highest number of charges) and keeps its charges:
     * they stay as they were, only clamped to the new highest number, never filled up (concept 9.3 P4; also a flask
     * without a charges component, which counts as full, keeps the number it had). Used by {@code /flaskborne affix} and
     * later by the smithing recipe (phase 12). For an invalid flask only {@code change} runs.
     *
     * @return the charges afterwards, -1 for an invalid flask
     */
    public static int changeKeepingCharges(@Nullable HolderLookup.Provider registries, ItemStack stack,
                                           java.util.function.Consumer<ItemStack> change) {
        FlaskStats before = FlaskStats.of(registries, stack);
        int charges = before.valid() ? charges(stack, before) : -1;
        change.accept(stack);
        return charges < 0 ? -1 : setCharges(registries, stack, charges);
    }

    /** Fills a valid flask. Returns the new charges or -1 for an unknown flask. */
    public static int fill(@Nullable HolderLookup.Provider registries, ItemStack stack) {
        return setCharges(registries, stack, Integer.MAX_VALUE);
    }

    /** Sort order: effect (life, mana, others), over time before instant, tier, id. */
    public static final Comparator<Holder.Reference<FlaskDefinition>> ORDER = Comparator
            .<Holder.Reference<FlaskDefinition>>comparingInt(h -> FlaskEffects.order(h.value().effect()))
            .thenComparing(h -> h.value().effect().toString())
            .thenComparing(h -> h.value().isInstant())
            .thenComparingInt(h -> h.value().tier())
            .thenComparing(h -> h.key().location().toString());

    /** One full flask per valid definition, sorted (creative tab, JEI). */
    public static List<ItemStack> allFlasks(@Nullable HolderLookup.Provider registries) {
        if (registries == null) {
            return List.of();
        }
        return registries.lookup(FlaskComponents.REGISTRY)
                .map(r -> r.listElements()
                        .filter(h -> h.value().isValid())
                        .sorted(ORDER)
                        .map(h -> create(registries, h.key()))
                        .toList())
                .orElse(List.of());
    }
}
