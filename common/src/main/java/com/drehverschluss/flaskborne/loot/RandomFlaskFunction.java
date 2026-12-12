package com.drehverschluss.flaskborne.loot;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.LootItemConditionalFunction;
import net.minecraft.world.level.storage.loot.functions.LootItemFunctionType;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

/**
 * Loot function {@code flaskborne:random_flask} with {@code {"tier": N}}: turns the item into a full flask of a random
 * valid definition of tier N ({@link FlaskLoot}). No valid definition of that tier: the item becomes empty (nothing
 * drops). Looting has no effect.
 *
 * <pre>{"type": "minecraft:item", "name": "flaskborne:flask", "functions": [{"function": "flaskborne:random_flask", "tier": 2}]}</pre>
 */
public class RandomFlaskFunction extends LootItemConditionalFunction {
    public static final MapCodec<RandomFlaskFunction> CODEC = RecordCodecBuilder.mapCodec(i -> commonFields(i)
            .and(ExtraCodecs.POSITIVE_INT.fieldOf("tier").forGetter(f -> f.tier))
            .apply(i, RandomFlaskFunction::new));

    /** The function type object; the loader registers it as {@code flaskborne:random_flask}. */
    public static final LootItemFunctionType<RandomFlaskFunction> TYPE = new LootItemFunctionType<>(CODEC);

    private final int tier;

    public RandomFlaskFunction(List<LootItemCondition> conditions, int tier) {
        super(conditions);
        this.tier = tier;
    }

    public int tier() {
        return tier;
    }

    @Override
    public LootItemFunctionType<RandomFlaskFunction> getType() {
        return TYPE;
    }

    @Override
    protected ItemStack run(ItemStack stack, LootContext context) {
        return FlaskLoot.randomFlask(context.getLevel().registryAccess(), tier, context.getRandom());
    }
}
