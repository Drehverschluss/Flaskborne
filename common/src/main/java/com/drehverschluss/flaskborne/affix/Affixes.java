package com.drehverschluss.flaskborne.affix;

import com.drehverschluss.flaskborne.affix.AffixComponents.Entry;
import com.drehverschluss.flaskborne.affix.AffixComponents.FlaskAffixes;
import com.drehverschluss.flaskborne.flask.FlaskDefinition;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** Looking up and drawing affixes, and the affixes of a flask stack. */
public final class Affixes {
    /** Order of lists (creative tab, JEI, commands): prefixes first, then by id. */
    public static final Comparator<Holder.Reference<AffixDefinition>> ORDER = Comparator
            .<Holder.Reference<AffixDefinition>>comparingInt(h -> h.value().slot() == AffixSlot.SUFFIX ? 1 : 0)
            .thenComparing(h -> h.key().location().toString());

    private Affixes() {}

    public static ResourceKey<AffixDefinition> key(ResourceLocation id) {
        return ResourceKey.create(AffixComponents.REGISTRY, id);
    }

    /** The affix the key points to, valid or not; empty if it is gone or the registries are not known. */
    public static Optional<AffixDefinition> lookup(@Nullable HolderLookup.Provider registries,
                                                   @Nullable ResourceKey<AffixDefinition> key) {
        if (registries == null || key == null) {
            return Optional.empty();
        }
        return registries.lookup(AffixComponents.REGISTRY).flatMap(r -> r.get(key)).map(Holder::value);
    }

    /** All affixes of the registry (valid or not), sorted by {@link #ORDER}. */
    public static List<Holder.Reference<AffixDefinition>> all(@Nullable HolderLookup.Provider registries) {
        if (registries == null) {
            return List.of();
        }
        return registries.lookup(AffixComponents.REGISTRY)
                .map(r -> r.listElements().sorted(ORDER).toList())
                .orElse(List.of());
    }

    /** Affixes that can be drawn (valid, weight above 0), of one slot or both (slot null), sorted. */
    public static List<Holder.Reference<AffixDefinition>> drawable(@Nullable HolderLookup.Provider registries,
                                                                   @Nullable AffixSlot slot) {
        List<Holder.Reference<AffixDefinition>> out = new ArrayList<>();
        for (Holder.Reference<AffixDefinition> h : all(registries)) {
            if (h.value().drawable() && (slot == null || h.value().slot() == slot)) {
                out.add(h);
            }
        }
        return out;
    }

    /**
     * The affixes a random template of this kind can give this flask: drawable ones of the slot that fit it
     * ({@link #whyNot}), sorted by id.
     */
    public static List<Holder.Reference<AffixDefinition>> drawableFor(@Nullable HolderLookup.Provider registries,
                                                                      AffixSlot slot, FlaskDefinition flask) {
        return drawable(registries, slot).stream().filter(h -> whyNot(h.key(), h.value(), flask) == null).toList();
    }

    /**
     * An affix drawn by weight from the list, null if it is empty. The list is sorted by id, so the same random numbers
     * always give the same affix.
     */
    @Nullable
    public static ResourceKey<AffixDefinition> pick(List<Holder.Reference<AffixDefinition>> list, RandomSource random) {
        long total = 0;
        for (Holder.Reference<AffixDefinition> h : list) {
            total += h.value().weight();
        }
        if (total <= 0) {
            return null;
        }
        long r = (long) (random.nextDouble() * total);
        for (Holder.Reference<AffixDefinition> h : list) {
            r -= h.value().weight();
            if (r < 0) {
                return h.key();
            }
        }
        return list.get(list.size() - 1).key();
    }

    /** The affix entry looked up. */
    public static ResolvedAffix resolve(@Nullable HolderLookup.Provider registries, AffixSlot slot, Entry entry) {
        return new ResolvedAffix(slot, entry.affix(), lookup(registries, entry.affix()).orElse(null), entry.roll());
    }

    /**
     * Can this affix be put onto a flask of this definition? The one check of the smithing recipe
     * ({@code flaskborne:flask_affix}) and {@code /flaskborne affix set} (concept 9.5): the affix is valid (a weight of 0 is
     * fine, it is only no longer drawn) and fits the flask ({@code applies_to}: effects, variants, tier).
     *
     * @return null if it can, otherwise why not (a restriction line such as "Only for over-time flasks")
     */
    @Nullable
    public static Component whyNot(ResourceKey<AffixDefinition> key, AffixDefinition affix, FlaskDefinition flask) {
        if (!affix.isValid() || affix.slot() == null) {
            return Component.translatable("tooltip.flaskborne.affix.invalid", key.location().toString());
        }
        return affix.misfit(flask);
    }

    /** The affixes component of a stack; {@link FlaskAffixes#NONE} without one (flasks from 0.1.0). */
    public static FlaskAffixes of(ItemStack stack) {
        return stack.getOrDefault(AffixComponents.AFFIXES, FlaskAffixes.NONE);
    }

    /** Sets or removes (entry empty) the affix of one slot on the stack; removes the component when nothing is left. */
    public static void set(ItemStack stack, AffixSlot slot, Optional<Entry> entry) {
        FlaskAffixes next = of(stack).with(slot, entry);
        if (next.isEmpty()) {
            stack.remove(AffixComponents.AFFIXES);
        } else {
            stack.set(AffixComponents.AFFIXES, next);
        }
    }
}
