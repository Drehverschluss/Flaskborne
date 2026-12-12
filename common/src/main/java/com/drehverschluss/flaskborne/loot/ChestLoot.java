package com.drehverschluss.flaskborne.loot;

import com.drehverschluss.flaskborne.Constants;
import com.drehverschluss.flaskborne.flask.Flasks;
import com.drehverschluss.flaskborne.recycle.FlaskMaterials;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DecoratedPotBlock;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.VaultBlock;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSet;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Flasks and shards in chests (concept 2.2 "Truhen"), called by the loader's global loot modifier for every rolled loot
 * table. The loader only calls it for the table that is opened directly (NeoForge applies global loot modifiers in
 * {@code LootTable.getRandomItems}; tables nested with {@code minecraft:loot_table} entries roll "raw"), so a chest
 * table that includes another one rolls once.
 *
 * <p>What counts as a chest, checked per roll:
 * <ol>
 *   <li>the table: type {@code minecraft:chest} (LootContextParamSets.CHEST, what vanilla and most structure mods declare),
 *       or no specific type ({@code minecraft:generic} / none) with {@code chests/} in the id path. Entity, block, fishing,
 *       archaeology, barter, gift and shearing tables have their own type and never count;</li>
 *   <li>but not decorated pots and dispensers by id: vanilla declares {@code pots/...} and {@code dispensers/...} tables
 *       with the chest type too;</li>
 *   <li>and not when the block at the roll's origin is a vault, a decorated pot or a dispenser/dropper. Vanilla's trial
 *       chamber vault tables ({@code chests/trial_chambers/reward*}) are of the chest type as well, and a vault rolls with
 *       the same parameters as a chest opened by a player; only the block tells them apart. The block is only looked at
 *       when its chunk is loaded on the server thread (never forces a chunk to load).</li>
 * </ol>
 * A vault or any other table only gets something through a rule that lists its id in {@code tables}.
 */
public final class ChestLoot {
    private static final Map<ResourceLocation, Boolean> CHEST_TABLES = new ConcurrentHashMap<>();

    /** One opening: the same opener at the same place in the same tick. */
    private record Opening(ResourceLocation dimension, Vec3 origin, long gameTime, @Nullable UUID opener) {}

    /**
     * The last opening this thread rolled for. A mod that rolls a second chest table inside the first one (without the
     * nested-table entry) would otherwise get a second result for the same opening.
     */
    private static final ThreadLocal<Opening> LAST = new ThreadLocal<>();

    private ChestLoot() {}

    static void clearCache() {
        CHEST_TABLES.clear();
    }

    /** Is this loot table a chest table (points 1 and 2 of the class comment)? Cached per id until the next reload. */
    public static boolean isChest(ServerLevel level, ResourceLocation table) {
        return CHEST_TABLES.computeIfAbsent(table, id -> {
            String path = id.getPath();
            if (path.startsWith("pots/") || path.startsWith("dispensers/")) {
                return false;
            }
            LootTable lootTable = level.getServer().reloadableRegistries()
                    .getLootTable(ResourceKey.create(Registries.LOOT_TABLE, id));
            LootContextParamSet type = lootTable.getParamSet();
            if (type == LootContextParamSets.CHEST) {
                return true;
            }
            return type == LootContextParamSets.ALL_PARAMS && path.contains("chests/");
        });
    }

    /**
     * Point 3 of the class comment: a vault, decorated pot or dispenser/dropper at the origin of the roll. False when there
     * is no origin or its chunk is not loaded on this thread ({@code getChunkNow} is null off the server thread).
     */
    public static boolean containerIsNoChest(LootContext context) {
        Vec3 origin = context.getParamOrNull(LootContextParams.ORIGIN);
        if (origin == null) {
            return false;
        }
        BlockPos pos = BlockPos.containing(origin);
        LevelChunk chunk = context.getLevel().getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
        if (chunk == null) {
            return false;
        }
        Block block = chunk.getBlockState(pos).getBlock();
        return block instanceof VaultBlock || block instanceof DecoratedPotBlock || block instanceof DispenserBlock;
    }

    /**
     * Adds what the matching rule rolls to {@code loot}. {@code table} is the id of the loot table that is rolled (the
     * loader knows it: NeoForge {@code LootContext#getQueriedLootTableId}).
     */
    public static ObjectArrayList<ItemStack> apply(ObjectArrayList<ItemStack> loot, LootContext context, ResourceLocation table) {
        ServerLevel level = context.getLevel();
        ResourceLocation dimension = level.dimension().location();
        boolean chest = isChest(level, table) && !containerIsNoChest(context);
        ChestLootRule rule = ChestLootRules.select(table, chest, dimension);
        if (rule == null || rule.none() || rule.flasks().isEmpty() && rule.shards().isEmpty()) {
            return loot;
        }
        if (!firstRollOfOpening(context, dimension)) {
            Constants.LOG.debug("Chest loot {}: second table of the same opening, not rolled again", table);
            return loot;
        }
        roll(loot, context, rule, table);
        return loot;
    }

    private static boolean firstRollOfOpening(LootContext context, ResourceLocation dimension) {
        Vec3 origin = context.getParamOrNull(LootContextParams.ORIGIN);
        if (origin == null) {
            return true;
        }
        Entity opener = context.getParamOrNull(LootContextParams.THIS_ENTITY);
        Opening opening = new Opening(dimension, origin, context.getLevel().getGameTime(),
                opener == null ? null : opener.getUUID());
        if (opening.equals(LAST.get())) {
            return false;
        }
        LAST.set(opening);
        return true;
    }

    /** Rolls the flask and the shards of {@code rule} into {@code loot} (also used by tests). */
    public static void roll(ObjectArrayList<ItemStack> loot, LootContext context, ChestLootRule rule, ResourceLocation table) {
        RandomSource random = context.getRandom();
        ItemStack flask = ItemStack.EMPTY;
        int shards = 0;
        if (rule.flasks().isPresent()) {
            ChestLootRule.FlaskRoll roll = rule.flasks().get();
            if (random.nextFloat() < roll.chance()) {
                int tier = pickTier(roll, random);
                flask = FlaskLoot.randomFlask(context.getLevel().registryAccess(), tier, random);
                if (!flask.isEmpty()) {
                    loot.add(flask);
                }
            }
        }
        if (rule.shards().isPresent()) {
            ChestLootRule.ShardRoll roll = rule.shards().get();
            if (random.nextFloat() < roll.chance()) {
                shards = roll.min() + random.nextInt(roll.max() - roll.min() + 1);
                if (shards > 0) {
                    loot.add(new ItemStack(FlaskMaterials.shard(), shards));
                }
            }
        }
        if (Constants.LOG.isDebugEnabled()) {
            Constants.LOG.debug("Chest loot {} in {}: rule {} -> flask {}, shards {}", table,
                    context.getLevel().dimension().location(), rule.name(),
                    flask.isEmpty() ? "-" : Objects.toString(Flasks.key(flask)), shards);
        }
    }

    /** A tier by weight. */
    static int pickTier(ChestLootRule.FlaskRoll roll, RandomSource random) {
        int r = random.nextInt(roll.totalWeight());
        for (Map.Entry<Integer, Integer> entry : roll.tiers().entrySet()) {
            r -= entry.getValue();
            if (r < 0) {
                return entry.getKey();
            }
        }
        return roll.tiers().keySet().iterator().next();
    }
}
