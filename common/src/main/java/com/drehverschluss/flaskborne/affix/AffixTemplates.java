package com.drehverschluss.flaskborne.affix;

import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** Template stacks: creating, rolling, looking up their affix. */
public final class AffixTemplates {
    private static Supplier<? extends Item> item = () -> {
        throw new IllegalStateException("Affix template item not registered yet");
    };

    private AffixTemplates() {}

    /** Set by the loader module when it registers the item. */
    public static void setItem(Supplier<? extends Item> templateItem) {
        item = templateItem;
    }

    public static Item item() {
        return item.get();
    }

    public static boolean isTemplate(ItemStack stack) {
        return !stack.isEmpty() && stack.is(item());
    }

    /** A template with this affix and roll (roll null = not rolled yet, it rolls in the inventory). */
    public static ItemStack create(ResourceKey<AffixDefinition> affix, @Nullable Float roll) {
        ItemStack stack = new ItemStack(item());
        stack.set(AffixComponents.AFFIX, affix);
        if (roll != null) {
            stack.set(AffixComponents.AFFIX_ROLL, AffixComponents.clampRoll(roll));
        }
        return stack;
    }

    /** One template without a roll per drawable affix, sorted (creative tab, JEI). */
    public static List<ItemStack> allTemplates(@Nullable HolderLookup.Provider registries) {
        return Affixes.drawable(registries, null).stream().map(h -> create(h.key(), null)).toList();
    }

    /**
     * The affix of a template looked up; its slot is the affix's own slot (prefix if the affix is gone). Null if the
     * template has no affix at all.
     */
    @Nullable
    public static ResolvedAffix resolve(@Nullable HolderLookup.Provider registries, ItemStack stack) {
        ResourceKey<AffixDefinition> key = stack.get(AffixComponents.AFFIX);
        if (key == null) {
            return null;
        }
        AffixDefinition def = Affixes.lookup(registries, key).orElse(null);
        AffixSlot slot = def != null && def.slot() != null ? def.slot() : AffixSlot.PREFIX;
        return new ResolvedAffix(slot, key, def, stack.get(AffixComponents.AFFIX_ROLL));
    }

    /**
     * Rolls what is missing (concept 9.2): without an affix one is drawn by weight from all drawable affixes, without a
     * roll it is drawn evenly from 0 to 1. A template whose affix is gone or invalid is not changed. Returns true if the
     * stack changed.
     */
    public static boolean roll(@Nullable HolderLookup.Provider registries, ItemStack stack, RandomSource random) {
        if (registries == null || !isTemplate(stack)) {
            return false;
        }
        boolean changed = false;
        ResourceKey<AffixDefinition> key = stack.get(AffixComponents.AFFIX);
        if (key == null) {
            key = Affixes.pick(registries, null, random);
            if (key == null) {
                return false;
            }
            stack.set(AffixComponents.AFFIX, key);
            changed = true;
        }
        AffixDefinition def = Affixes.lookup(registries, key).orElse(null);
        if (def == null || !def.isValid()) {
            return changed;
        }
        if (!stack.has(AffixComponents.AFFIX_ROLL)) {
            stack.set(AffixComponents.AFFIX_ROLL, random.nextFloat());
            changed = true;
        }
        return changed;
    }
}
