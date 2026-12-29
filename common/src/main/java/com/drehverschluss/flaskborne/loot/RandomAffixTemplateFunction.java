package com.drehverschluss.flaskborne.loot;

import com.drehverschluss.flaskborne.affix.AffixSlot;
import com.drehverschluss.flaskborne.affix.AffixTemplates;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.Dynamic;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Optional;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.LootItemConditionalFunction;
import net.minecraft.world.level.storage.loot.functions.LootItemFunctionType;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import org.jetbrains.annotations.Nullable;

/**
 * Loot function {@code flaskborne:random_affix_template} (concept 9.2, 10): turns the item into random affix templates, as many
 * as the stack had (a {@code set_count} before it counts). Which affix a template gives is drawn after smithing. The random
 * numbers come from the loot context (Lootr rolls per player). No drawable affix of the kind: the item becomes empty.
 *
 * <pre>{"function": "flaskborne:random_affix_template", "slot": "suffix"}</pre>
 *
 * {@code slot} is {@code prefix}, {@code suffix} or {@code any} (default, either with the same chance). {@code roll_min} and
 * {@code roll_max} of 0.2.0 are still read and ignored ({@link LegacyRolls}).
 */
public class RandomAffixTemplateFunction extends LootItemConditionalFunction {
    private static final Codec<String> SLOT_CODEC = Codec.STRING.validate(s -> s.equals("any") || AffixSlot.byName(s) != null
            ? DataResult.success(s) : DataResult.error(() -> "slot must be prefix, suffix or any (is '" + s + "')"));

    public static final MapCodec<RandomAffixTemplateFunction> CODEC = RecordCodecBuilder.<RandomAffixTemplateFunction>mapCodec(i -> commonFields(i)
            .and(SLOT_CODEC.optionalFieldOf("slot", "any").forGetter(f -> f.slot))
            .and(Codec.PASSTHROUGH.optionalFieldOf("roll_min").forGetter(f -> Optional.empty()))
            .and(Codec.PASSTHROUGH.optionalFieldOf("roll_max").forGetter(f -> Optional.empty()))
            .apply(i, RandomAffixTemplateFunction::read));

    /** The function type object; the loader registers it as {@code flaskborne:random_affix_template}. */
    public static final LootItemFunctionType<RandomAffixTemplateFunction> TYPE = new LootItemFunctionType<>(CODEC);

    private final String slot;

    public RandomAffixTemplateFunction(List<LootItemCondition> conditions, String slot) {
        super(conditions);
        this.slot = slot;
    }

    private static RandomAffixTemplateFunction read(List<LootItemCondition> conditions, String slot,
                                                    Optional<Dynamic<?>> rollMin, Optional<Dynamic<?>> rollMax) {
        if (rollMin.isPresent() || rollMax.isPresent()) {
            LegacyRolls.seen();
        }
        return new RandomAffixTemplateFunction(conditions, slot);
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
        AffixSlot kind = AffixTemplates.drawSlot(context.getLevel().registryAccess(), slot(), context.getRandom());
        return kind == null || stack.isEmpty() ? ItemStack.EMPTY : AffixTemplates.random(kind, stack.getCount());
    }
}
