package com.drehverschluss.flaskborne.loot;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;

/**
 * One mob drop rule from {@code data/<namespace>/flaskborne/mob_drops/<name>.json} (concept 9.6). A rule picks mobs with
 * {@code entities} (ids and {@code #tags}, one is enough) and/or {@code markers} (marker ids such as
 * {@code apotheosis:invader}, one is enough), narrowed by {@code require} (tags, all needed) and {@code exclude} (ids and
 * tags). Then it either gives nothing ({@code none}) or rolls {@code flasks}, {@code shards} and {@code templates}
 * ({@link LootRolls}). Per death only one rule counts ({@link MobDropRules#select}).
 *
 * @param source file the rule comes from (for logs and as tie breaker)
 * @param index  position of the rule in its file
 */
public record MobDropRule(ResourceLocation source, int index, int priority, EntityMatcher entities,
                          List<TagKey<EntityType<?>>> require, Set<ResourceLocation> markers, EntityMatcher exclude,
                          boolean none, LootRolls rolls) {
    /** Keys a rule may have; others get a WARN line (most likely a typo). */
    public static final Set<String> KEYS = Set.of("priority", "entities", "require", "markers", "exclude", "none",
            "flasks", "shards", "templates");

    /** How exact a match is: by marker (beats an id and a tag). */
    public static final int BY_MARKER = 3;

    static final Codec<MobDropRule> CODEC = RecordCodecBuilder.<MobDropRule>create(i -> i.group(
            Codec.INT.optionalFieldOf("priority", 0).forGetter(MobDropRule::priority),
            EntityMatcher.CODEC.optionalFieldOf("entities", EntityMatcher.EMPTY).forGetter(MobDropRule::entities),
            EntityMatcher.TAGS_CODEC.optionalFieldOf("require", List.of()).forGetter(MobDropRule::require),
            ResourceLocation.CODEC.listOf().optionalFieldOf("markers", List.of()).forGetter(r -> List.copyOf(r.markers())),
            EntityMatcher.CODEC.optionalFieldOf("exclude", EntityMatcher.EMPTY).forGetter(MobDropRule::exclude),
            Codec.BOOL.optionalFieldOf("none", false).forGetter(MobDropRule::none),
            LootRolls.FlaskRoll.CODEC.optionalFieldOf("flasks").forGetter(r -> r.rolls().flasks()),
            LootRolls.ShardRoll.CODEC.optionalFieldOf("shards").forGetter(r -> r.rolls().shards()),
            LootRolls.TemplateRoll.CODEC.optionalFieldOf("templates").forGetter(r -> r.rolls().templates())
    ).apply(i, (priority, entities, require, markers, exclude, none, flasks, shards, templates) -> new MobDropRule(
            MobDropRules.UNSET, 0, priority, entities, List.copyOf(require), Set.copyOf(markers), exclude, none,
            new LootRolls(flasks, shards, templates)))).validate(MobDropRule::check);

    /** How mob drop rule files are read. */
    static final RuleFiles.Kind<MobDropRule> FILES = new RuleFiles.Kind<>("mob drop", CODEC, KEYS, MobDropRule::at);

    private static DataResult<MobDropRule> check(MobDropRule rule) {
        List<String> problems = new ArrayList<>();
        if (rule.entities.isEmpty() && rule.markers.isEmpty()) {
            problems.add("selects nothing: give 'entities' or 'markers'");
        }
        if (rule.none && !rule.rolls.isEmpty()) {
            problems.add("\"none\": true gives nothing, it cannot also have 'flasks', 'shards' or 'templates'");
        }
        return problems.isEmpty() ? DataResult.success(rule) : DataResult.error(() -> String.join("; ", problems));
    }

    /** A copy with the file and the position in it. */
    MobDropRule at(ResourceLocation file, int position) {
        return new MobDropRule(file, position, priority, entities, require, markers, exclude, none, rolls);
    }

    /** Can this rule count for this type at all: not excluded and every {@code require} tag holds it. */
    public boolean allows(EntityType<?> type, ResourceLocation id) {
        if (exclude.match(type, id) > 0) {
            return false;
        }
        for (TagKey<EntityType<?>> tag : require) {
            if (!type.is(tag)) {
                return false;
            }
        }
        return true;
    }

    /** "flaskborne:bosses#0" */
    public String name() {
        return source + "#" + index;
    }
}
