package com.drehverschluss.flaskborne.registry;

import com.drehverschluss.flaskborne.Constants;
import com.drehverschluss.flaskborne.flask.Flasks;
import com.drehverschluss.flaskborne.loot.ChestLoot;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.common.loot.LootModifier;

/**
 * Global loot modifier {@code flaskborne:chest_loot}: flasks and shards in chests by the chest loot rules
 * ({@code data/<ns>/flaskborne/chest_loot/*.json}, logic in {@link ChestLoot}). Runs for every loot table that is rolled
 * directly; the rules decide which ones get something. It also gives every flask in the loot of any table the rarity of
 * its definition (phase 6.5): flasks a pack's table makes with {@code minecraft:set_components} land in a chest or on the
 * ground without passing a copy.
 */
public final class ChestLootModifier extends LootModifier {
    public static final MapCodec<ChestLootModifier> CODEC = RecordCodecBuilder.mapCodec(
            i -> codecStart(i).apply(i, ChestLootModifier::new));

    public ChestLootModifier(LootItemCondition[] conditions) {
        super(conditions);
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> generatedLoot, LootContext context) {
        try {
            ObjectArrayList<ItemStack> loot = ChestLoot.apply(generatedLoot, context, context.getQueriedLootTableId());
            for (ItemStack stack : loot) {
                Flasks.alignRarity(context.getLevel().registryAccess(), stack);
            }
            return loot;
        } catch (RuntimeException e) {
            // never break the loot of a chest because of Flaskborne
            if (!failed) {
                failed = true;
                Constants.LOG.error("Chest loot failed for {}, the chest keeps its normal loot (logged once)",
                        context.getQueriedLootTableId(), e);
            }
            return generatedLoot;
        }
    }

    private static volatile boolean failed;

    @Override
    public MapCodec<? extends IGlobalLootModifier> codec() {
        return CODEC;
    }
}
