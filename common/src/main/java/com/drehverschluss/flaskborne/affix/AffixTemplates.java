package com.drehverschluss.flaskborne.affix;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * Template stacks (concept 10): random templates of two kinds (prefix, suffix), which stack, and templates with a fixed
 * affix (found in 0.2.0, commands, packs).
 */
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

    /** {@code count} random templates of this kind: affix and value are drawn after smithing. They all stack. */
    public static ItemStack random(AffixSlot slot, int count) {
        ItemStack stack = new ItemStack(item(), count);
        stack.set(AffixComponents.AFFIX_SLOT, slot);
        return stack;
    }

    /** The same as full stacks and a rest (nothing for a count of 0). */
    public static List<ItemStack> randomStacks(AffixSlot slot, int count) {
        List<ItemStack> out = new ArrayList<>();
        int max = new ItemStack(item()).getMaxStackSize();
        for (int left = count; left > 0; left -= max) {
            out.add(random(slot, Math.min(left, max)));
        }
        return out;
    }

    /** A template with a fixed affix (roll null = only the value is drawn after smithing). */
    public static ItemStack create(ResourceKey<AffixDefinition> affix, @Nullable Float roll) {
        ItemStack stack = new ItemStack(item());
        stack.set(AffixComponents.AFFIX, affix);
        if (roll != null) {
            stack.set(AffixComponents.AFFIX_ROLL, AffixComponents.clampRoll(roll));
        }
        return stack;
    }

    /** One random template per kind that has a drawable affix, prefix first (creative tab, JEI). */
    public static List<ItemStack> allTemplates(@Nullable HolderLookup.Provider registries) {
        return Arrays.stream(AffixSlot.values()).filter(slot -> !Affixes.drawable(registries, slot).isEmpty())
                .map(slot -> random(slot, 1)).toList();
    }

    /**
     * The fixed affix of a template looked up; its slot is the affix's own slot (prefix if the affix is gone). Null for a
     * random template and one without any data.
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

    /** The kind of a random template; null for a template with a fixed affix or without any data. */
    @Nullable
    public static AffixSlot randomSlot(ItemStack stack) {
        return stack.has(AffixComponents.AFFIX) ? null : stack.get(AffixComponents.AFFIX_SLOT);
    }

    /**
     * A kind for loot: the wanted one, or for null either with the same chance (the other one if a pack left a kind without
     * a drawable affix). Null if there is nothing to draw.
     */
    @Nullable
    public static AffixSlot drawSlot(@Nullable HolderLookup.Provider registries, @Nullable AffixSlot wanted, RandomSource random) {
        List<AffixSlot> slots = Arrays.stream(AffixSlot.values())
                .filter(slot -> (wanted == null || wanted == slot) && !Affixes.drawable(registries, slot).isEmpty()).toList();
        return slots.isEmpty() ? null : slots.get(slots.size() == 1 ? 0 : random.nextInt(slots.size()));
    }

    /**
     * A template without any data ({@code /give}, old quest rewards) gets a kind, prefix or suffix with the same chance, for
     * the whole stack. Every other template stays as it is. Returns true if the stack changed.
     */
    public static boolean ensureKind(@Nullable HolderLookup.Provider registries, ItemStack stack, RandomSource random) {
        if (registries == null || !isTemplate(stack) || stack.has(AffixComponents.AFFIX) || stack.has(AffixComponents.AFFIX_SLOT)) {
            return false;
        }
        AffixSlot slot = drawSlot(registries, null, random);
        if (slot == null) {
            return false;
        }
        stack.set(AffixComponents.AFFIX_SLOT, slot);
        return true;
    }
}
