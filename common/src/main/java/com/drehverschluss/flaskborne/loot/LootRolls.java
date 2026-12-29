package com.drehverschluss.flaskborne.loot;

import com.drehverschluss.flaskborne.affix.AffixSlot;
import com.drehverschluss.flaskborne.affix.AffixTemplates;
import com.drehverschluss.flaskborne.flask.Flasks;
import com.drehverschluss.flaskborne.recycle.FlaskMaterials;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * The results a chest loot rule or a mob drop rule can roll (concept 4.11, 9.6): {@code flasks}, {@code shards} and
 * {@code templates}, each optional. One place for both kinds of rules, so a chest and a mob roll the same way.
 *
 * <p>Order of the random numbers: flask, shards, templates. A rule without {@code templates} draws exactly the numbers it
 * drew before templates existed.
 */
public record LootRolls(Optional<FlaskRoll> flasks, Optional<ShardRoll> shards, Optional<TemplateRoll> templates) {
    public static final LootRolls NONE = new LootRolls(Optional.empty(), Optional.empty(), Optional.empty());

    /** Keys of the result objects (for the WARN line about unknown keys). */
    public static final Map<String, Set<String>> RESULT_KEYS = Map.of(
            "flasks", Set.of("chance", "tiers"),
            "shards", Set.of("chance", "min", "max"),
            "templates", Set.of("chance", "min", "max", "slot", "roll_min", "roll_max"));

    /** A flask with {@code chance} (0 to 1); the tier by weight, then a random valid definition of that tier. */
    public record FlaskRoll(float chance, Map<Integer, Integer> tiers) {
        public static final Codec<FlaskRoll> CODEC = RecordCodecBuilder.<FlaskRoll>create(i -> i.group(
                Codec.floatRange(0, 1).fieldOf("chance").forGetter(FlaskRoll::chance),
                TierCodecs.tierMap(ExtraCodecs.POSITIVE_INT).fieldOf("tiers").forGetter(FlaskRoll::tiers)
        ).apply(i, FlaskRoll::new)).validate(r -> r.tiers().isEmpty()
                ? DataResult.error(() -> "'flasks.tiers' is empty") : DataResult.success(r));

        public int totalWeight() {
            return tiers.values().stream().mapToInt(Integer::intValue).sum();
        }

        /** A tier by weight. */
        public int pickTier(RandomSource random) {
            int r = random.nextInt(totalWeight());
            for (Map.Entry<Integer, Integer> entry : tiers.entrySet()) {
                r -= entry.getValue();
                if (r < 0) {
                    return entry.getKey();
                }
            }
            return tiers.keySet().iterator().next();
        }
    }

    /** {@code min} to {@code max} shards (both included) with {@code chance} (0 to 1). */
    public record ShardRoll(float chance, int min, int max) {
        public static final Codec<ShardRoll> CODEC = RecordCodecBuilder.<ShardRoll>create(i -> i.group(
                Codec.floatRange(0, 1).fieldOf("chance").forGetter(ShardRoll::chance),
                ExtraCodecs.NON_NEGATIVE_INT.fieldOf("min").forGetter(ShardRoll::min),
                ExtraCodecs.POSITIVE_INT.fieldOf("max").forGetter(ShardRoll::max)
        ).apply(i, ShardRoll::new)).validate(r -> r.min() > r.max()
                ? DataResult.error(() -> "'shards.min' (" + r.min() + ") is greater than 'shards.max' (" + r.max() + ")")
                : DataResult.success(r));
    }

    /**
     * {@code min} to {@code max} random affix templates (both included, 1 and 1 by default) with {@code chance} (0 to 1).
     * {@code slot}: {@code prefix}, {@code suffix} or {@code any} (default: each template is either with the same chance).
     * {@code roll_min} and {@code roll_max} of 0.2.0 are ignored ({@link LegacyRolls}).
     */
    public record TemplateRoll(float chance, int min, int max, String slot) {
        private static final Codec<String> SLOT_CODEC = Codec.STRING.validate(s -> s.equals("any") || AffixSlot.byName(s) != null
                ? DataResult.success(s) : DataResult.error(() -> "'templates.slot' must be prefix, suffix or any (is '" + s + "')"));

        public static final Codec<TemplateRoll> CODEC = RecordCodecBuilder.<TemplateRoll>create(i -> i.group(
                Codec.floatRange(0, 1).fieldOf("chance").forGetter(TemplateRoll::chance),
                ExtraCodecs.NON_NEGATIVE_INT.optionalFieldOf("min", 1).forGetter(TemplateRoll::min),
                ExtraCodecs.POSITIVE_INT.optionalFieldOf("max", 1).forGetter(TemplateRoll::max),
                SLOT_CODEC.optionalFieldOf("slot", "any").forGetter(TemplateRoll::slot)
        ).apply(i, TemplateRoll::new)).validate(r -> r.min() > r.max()
                ? DataResult.error(() -> "'templates.min' (" + r.min() + ") is greater than 'templates.max' (" + r.max() + ")")
                : DataResult.success(r));

        /** The slot filter, null for any. */
        @Nullable
        public AffixSlot affixSlot() {
            return AffixSlot.byName(slot);
        }
    }

    /** Does this roll anything at all? */
    public boolean isEmpty() {
        return flasks.isEmpty() && shards.isEmpty() && templates.isEmpty();
    }

    /** What one roll gave (for logs and tests); templates of the same kind are one stack. */
    public record Rolled(ItemStack flask, int shards, List<ItemStack> templates) {
        public static final Rolled NOTHING = new Rolled(ItemStack.EMPTY, 0, List.of());

        public boolean isEmpty() {
            return flask.isEmpty() && shards == 0 && templates.isEmpty();
        }

        public List<ItemStack> stacks() {
            List<ItemStack> out = new ArrayList<>();
            if (!flask.isEmpty()) {
                out.add(flask);
            }
            if (shards > 0) {
                out.add(new ItemStack(FlaskMaterials.shard(), shards));
            }
            out.addAll(templates);
            return out;
        }

        /** "flask flaskborne:life_overtime_t2, shards 2, templates prefix x1 suffix x1" (for debug lines). */
        @Override
        public String toString() {
            ResourceKey<?> flaskKey = flask.isEmpty() ? null : Flasks.key(flask);
            StringBuilder names = new StringBuilder();
            for (ItemStack template : templates) {
                AffixSlot slot = AffixTemplates.randomSlot(template);
                names.append(' ').append(slot == null ? "?" : slot.getSerializedName()).append(" x").append(template.getCount());
            }
            return "flask " + (flaskKey == null ? "-" : flaskKey.location()) + ", shards " + shards + ", templates"
                    + (names.isEmpty() ? " -" : names);
        }
    }

    /**
     * Rolls flask, shards and templates and gives every non-empty stack to {@code out}. A tier or slot without a valid
     * definition or drawable affix gives nothing for that part.
     */
    public Rolled roll(@Nullable HolderLookup.Provider registries, RandomSource random, Consumer<ItemStack> out) {
        ItemStack flask = ItemStack.EMPTY;
        int shardCount = 0;
        List<ItemStack> rolledTemplates = List.of();
        if (flasks.isPresent()) {
            FlaskRoll roll = flasks.get();
            if (random.nextFloat() < roll.chance()) {
                flask = FlaskLoot.randomFlask(registries, roll.pickTier(random), random);
                if (!flask.isEmpty()) {
                    out.accept(flask);
                }
            }
        }
        if (shards.isPresent()) {
            ShardRoll roll = shards.get();
            if (random.nextFloat() < roll.chance()) {
                shardCount = roll.min() + random.nextInt(roll.max() - roll.min() + 1);
                if (shardCount > 0) {
                    out.accept(new ItemStack(FlaskMaterials.shard(), shardCount));
                }
            }
        }
        if (templates.isPresent() && registries != null) {
            TemplateRoll roll = templates.get();
            if (random.nextFloat() < roll.chance()) {
                int count = roll.min() + random.nextInt(roll.max() - roll.min() + 1);
                rolledTemplates = randomTemplates(registries, roll.affixSlot(), count, random);
                rolledTemplates.forEach(out);
            }
        }
        return new Rolled(flask, shardCount, rolledTemplates);
    }

    /** {@code count} random templates, each of the wanted kind or (null) of either; one stack per kind and 16 templates. */
    private static List<ItemStack> randomTemplates(HolderLookup.Provider registries, @Nullable AffixSlot wanted, int count,
                                                   RandomSource random) {
        int[] counts = new int[AffixSlot.values().length];
        for (int i = 0; i < count; i++) {
            AffixSlot slot = AffixTemplates.drawSlot(registries, wanted, random);
            if (slot == null) {
                return List.of();
            }
            counts[slot.ordinal()]++;
        }
        List<ItemStack> out = new ArrayList<>();
        for (AffixSlot slot : AffixSlot.values()) {
            out.addAll(AffixTemplates.randomStacks(slot, counts[slot.ordinal()]));
        }
        return out;
    }
}
