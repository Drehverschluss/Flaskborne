package com.drehverschluss.flaskborne.loot;

import com.drehverschluss.flaskborne.affix.AffixDefinition;
import com.drehverschluss.flaskborne.affix.AffixSlot;
import com.drehverschluss.flaskborne.affix.AffixTemplates;
import com.drehverschluss.flaskborne.affix.Affixes;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.LootItemConditionalFunction;
import net.minecraft.world.level.storage.loot.functions.LootItemFunctionType;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import org.jetbrains.annotations.Nullable;

/**
 * Loot function {@code flaskborne:random_affix_template} (concept 9.2): turns the item into an affix template with an
 * affix drawn by weight and a roll drawn evenly between {@code roll_min} and {@code roll_max}. The random numbers come
 * from the loot context (Lootr rolls per player). No drawable affix: the item becomes empty.
 *
 * <pre>{"function": "flaskborne:random_affix_template", "slot": "suffix", "roll_min": 0.25, "roll_max": 1}</pre>
 *
 * @param slot {@code prefix}, {@code suffix} or {@code any} (default)
 */
public class RandomAffixTemplateFunction extends LootItemConditionalFunction {
    private static final Codec<String> SLOT_CODEC = Codec.STRING.validate(s -> s.equals("any") || AffixSlot.byName(s) != null
            ? DataResult.success(s) : DataResult.error(() -> "slot must be prefix, suffix or any (is '" + s + "')"));

    public static final MapCodec<RandomAffixTemplateFunction> CODEC = RecordCodecBuilder.<RandomAffixTemplateFunction>mapCodec(i -> commonFields(i)
            .and(SLOT_CODEC.optionalFieldOf("slot", "any").forGetter(f -> f.slot))
            .and(Codec.floatRange(0, 1).optionalFieldOf("roll_min", 0F).forGetter(f -> f.rollMin))
            .and(Codec.floatRange(0, 1).optionalFieldOf("roll_max", 1F).forGetter(f -> f.rollMax))
            .apply(i, RandomAffixTemplateFunction::new))
            .validate(f -> f.rollMax >= f.rollMin ? DataResult.success(f)
                    : DataResult.error(() -> "roll_max (" + f.rollMax + ") is less than roll_min (" + f.rollMin + ")"));

    /** The function type object; the loader registers it as {@code flaskborne:random_affix_template}. */
    public static final LootItemFunctionType<RandomAffixTemplateFunction> TYPE = new LootItemFunctionType<>(CODEC);

    private final String slot;
    private final float rollMin;
    private final float rollMax;

    public RandomAffixTemplateFunction(List<LootItemCondition> conditions, String slot, float rollMin, float rollMax) {
        super(conditions);
        this.slot = slot;
        this.rollMin = rollMin;
        this.rollMax = rollMax;
    }

    @Override
    public LootItemFunctionType<RandomAffixTemplateFunction> getType() {
        return TYPE;
    }

    /** The slot filter, null for any. */
    @Nullable
    public AffixSlot slot() {
        return AffixSlot.byName(slot);
    }

    @Override
    protected ItemStack run(ItemStack stack, LootContext context) {
        return randomTemplate(context.getLevel().registryAccess(), slot(), rollMin, rollMax, context.getRandom());
    }

    /** A template with an affix by weight and a roll between min and max; empty if no affix can be drawn. */
    public static ItemStack randomTemplate(net.minecraft.core.HolderLookup.Provider registries, @Nullable AffixSlot slot,
                                           float rollMin, float rollMax, RandomSource random) {
        ResourceKey<AffixDefinition> key = Affixes.pick(registries, slot, random);
        if (key == null) {
            return ItemStack.EMPTY;
        }
        return AffixTemplates.create(key, rollMin + random.nextFloat() * (rollMax - rollMin));
    }
}
