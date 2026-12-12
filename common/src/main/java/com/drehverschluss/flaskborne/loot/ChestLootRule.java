package com.drehverschluss.flaskborne.loot;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;

/**
 * One chest loot rule from {@code data/<namespace>/flaskborne/chest_loot/<name>.json}. A rule picks loot tables with
 * {@code tables} (exact ids, any kind of table, e.g. trial chamber vaults), {@code patterns} (Java regular expressions
 * searched in the table id, chests only) and {@code any_chest} (every chest), limited by {@code dimensions} (empty = all).
 * Then it either excludes them ({@code none}) or rolls {@code flasks} and {@code shards}. Per chest only the matching
 * rule with the highest {@code priority} counts ({@link ChestLootRules#select}).
 *
 * @param source     file the rule comes from (for logs and as tie breaker)
 * @param index      position of the rule in its file
 */
public record ChestLootRule(ResourceLocation source, int index, int priority, Set<ResourceLocation> tables,
                            List<Pattern> patterns, Set<ResourceLocation> dimensions, boolean anyChest, boolean none,
                            Optional<FlaskRoll> flasks, Optional<ShardRoll> shards) {
    /** Keys a rule may have; others get a WARN line (most likely a typo). */
    public static final Set<String> KEYS = Set.of("priority", "tables", "patterns", "dimensions", "any_chest", "none",
            "flasks", "shards");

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

    static final Codec<Pattern> PATTERN = Codec.STRING.comapFlatMap(s -> {
        try {
            return DataResult.success(Pattern.compile(s));
        } catch (PatternSyntaxException e) {
            return DataResult.error(() -> "Not a valid regular expression '" + s + "': " + e.getDescription());
        }
    }, Pattern::pattern);

    /** The fields of one rule; source and index are filled in by the loader. */
    static final Codec<ChestLootRule> CODEC = RecordCodecBuilder.<ChestLootRule>create(i -> i.group(
            Codec.INT.optionalFieldOf("priority", 0).forGetter(ChestLootRule::priority),
            ResourceLocation.CODEC.listOf().optionalFieldOf("tables", List.of()).forGetter(r -> List.copyOf(r.tables())),
            PATTERN.listOf().optionalFieldOf("patterns", List.of()).forGetter(ChestLootRule::patterns),
            ResourceLocation.CODEC.listOf().optionalFieldOf("dimensions", List.of()).forGetter(r -> List.copyOf(r.dimensions())),
            Codec.BOOL.optionalFieldOf("any_chest", false).forGetter(ChestLootRule::anyChest),
            Codec.BOOL.optionalFieldOf("none", false).forGetter(ChestLootRule::none),
            FlaskRoll.CODEC.optionalFieldOf("flasks").forGetter(ChestLootRule::flasks),
            ShardRoll.CODEC.optionalFieldOf("shards").forGetter(ChestLootRule::shards)
    ).apply(i, (priority, tables, patterns, dimensions, anyChest, none, flasks, shards) -> new ChestLootRule(
            ChestLootRules.UNSET, 0, priority, Set.copyOf(tables), List.copyOf(patterns), Set.copyOf(dimensions), anyChest,
            none, flasks, shards))).validate(ChestLootRule::check);

    private static DataResult<ChestLootRule> check(ChestLootRule rule) {
        List<String> problems = new ArrayList<>();
        if (rule.tables.isEmpty() && rule.patterns.isEmpty() && !rule.anyChest) {
            problems.add("selects nothing: give 'tables', 'patterns' or \"any_chest\": true");
        }
        if (rule.none && (rule.flasks.isPresent() || rule.shards.isPresent())) {
            problems.add("\"none\": true excludes the tables, it cannot also have 'flasks' or 'shards'");
        }
        return problems.isEmpty() ? DataResult.success(rule) : DataResult.error(() -> String.join("; ", problems));
    }

    /** A copy with the file and the position in it. */
    ChestLootRule at(ResourceLocation file, int position) {
        return new ChestLootRule(file, position, priority, tables, patterns, dimensions, anyChest, none, flasks, shards);
    }

    /**
     * How this rule matches the table: 3 = listed in {@code tables}, 2 = a pattern matches (chests only), 1 =
     * {@code any_chest} (chests only), 0 = no match (also when the dimension does not fit).
     */
    public int match(ResourceLocation table, boolean chest, ResourceLocation dimension) {
        if (!dimensions.isEmpty() && !dimensions.contains(dimension)) {
            return 0;
        }
        if (tables.contains(table)) {
            return 3;
        }
        if (!chest) {
            return 0;
        }
        String id = table.toString();
        for (Pattern pattern : patterns) {
            if (pattern.matcher(id).find()) {
                return 2;
            }
        }
        return anyChest ? 1 : 0;
    }

    /** "flaskborne:vanilla_tier_2#0" */
    public String name() {
        return source + "#" + index;
    }
}
