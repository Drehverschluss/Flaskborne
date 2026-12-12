package com.drehverschluss.flaskborne.flask;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * Rules for flask stacks: which definition a stack uses, quality, charges. Charges are always changed on the stack
 * that is there ({@code stack.set}), never by putting a new stack into the slot: Curios/Accessories would treat that
 * as unequip + equip (concept 3.1).
 */
public final class Flasks {
    /** Highest quality in percent (the source of quality comes in phase 6). */
    public static final int MAX_QUALITY = 20;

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

    /** A new flask of this definition. New flasks are full: without the charges component a flask counts as full. */
    public static ItemStack create(ResourceKey<FlaskDefinition> definition) {
        ItemStack stack = new ItemStack(item());
        stack.set(FlaskComponents.FLASK, definition);
        return stack;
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

    /** Effective highest number of charges: max_charges x (1 + quality / 100), rounded down. */
    public static int maxCharges(FlaskDefinition def, int quality) {
        return (int) ((long) def.maxCharges() * (100 + quality) / 100);
    }

    /** Effective amount of one sip: amount x (1 + quality / 100). */
    public static float amount(FlaskDefinition def, int quality) {
        return def.amount() * (1 + quality / 100f);
    }

    /** Current charges, between 0 and the effective highest number; missing component = full. */
    public static int charges(ItemStack stack, FlaskDefinition def) {
        int max = maxCharges(def, quality(stack));
        return Mth.clamp(stack.getOrDefault(FlaskComponents.CHARGES, max), 0, max);
    }

    /**
     * Sets the charges on this stack (kept between 0 and the effective highest number). Does nothing for an unknown
     * or invalid flask. Returns the new charges or -1 if nothing was changed.
     */
    public static int setCharges(@Nullable HolderLookup.Provider registries, ItemStack stack, int value) {
        FlaskDefinition def = validDefinition(registries, stack);
        if (def == null) {
            return -1;
        }
        int charges = Mth.clamp(value, 0, maxCharges(def, quality(stack)));
        stack.set(FlaskComponents.CHARGES, charges);
        return charges;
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
                        .map(h -> create(h.key()))
                        .toList())
                .orElse(List.of());
    }
}
