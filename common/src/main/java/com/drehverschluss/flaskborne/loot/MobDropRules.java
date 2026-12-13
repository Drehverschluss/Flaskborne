package com.drehverschluss.flaskborne.loot;

import com.drehverschluss.flaskborne.Constants;
import com.drehverschluss.flaskborne.charge.MobMarkers;
import com.google.gson.JsonElement;
import com.mojang.serialization.DataResult;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

/**
 * The loaded mob drop rules ({@code data/<namespace>/flaskborne/mob_drops/<name>.json}, concept 9.6). Files work like the
 * chest loot rules: files of several packs complement each other, a file with the same id in a pack higher up replaces
 * the lower one (switch one off with {@code {"rules": []}}), a file is one rule or {@code {"rules": [ ... ]}}, a broken
 * file gets one WARN line ({@link RuleFiles}).
 *
 * <p>Per death exactly one rule counts: the highest {@code priority}; on equal priority the more exact selection (marker
 * before id before tag); then the file id that sorts first, then the position in the file. The choice by type is cached
 * per entity type until the next reload of the rules or the tags; only rules with {@code markers} that could beat it are
 * asked per mob (markers belong to the single mob, not to its type).
 */
public final class MobDropRules {
    /** Placeholder source of a rule that was not loaded from a file. */
    static final ResourceLocation UNSET = Constants.id("unset");

    private static volatile List<MobDropRule> rules = List.of();

    /** The choice by type, and the marker rules that could still beat it (in the order they are tried). */
    private record TypeChoice(@Nullable MobDropRule best, List<MobDropRule> markerRules) {}

    private static final Map<EntityType<?>, TypeChoice> CHOICES = new ConcurrentHashMap<>();

    /** Priority first (high to low), then file id and position. */
    private static final Comparator<MobDropRule> ORDER = Comparator
            .comparingInt((MobDropRule r) -> -r.priority())
            .thenComparing(r -> r.source().toString())
            .thenComparingInt(MobDropRule::index);

    private MobDropRules() {}

    /** Replaces all rules with the ones in {@code files}; one WARN line per rule with a marker id Flaskborne does not know. */
    public static RuleFiles.LoadResult load(Map<ResourceLocation, JsonElement> files) {
        List<MobDropRule> loaded = new ArrayList<>();
        RuleFiles.LoadResult result = RuleFiles.load(MobDropRule.FILES, files, loaded);
        for (MobDropRule rule : loaded) {
            TreeSet<ResourceLocation> unknown = new TreeSet<>(rule.markers());
            unknown.removeAll(MobMarkers.KNOWN_IDS);
            if (!unknown.isEmpty()) {
                Constants.LOG.warn("Mob drop rule {}: unknown marker id(s) {} never match (known: {})", rule.name(), unknown,
                        new TreeSet<>(MobMarkers.KNOWN_IDS));
            }
        }
        set(loaded);
        return result;
    }

    /** Sets the rules (also for tests) and forgets the cached choices. */
    public static void set(List<MobDropRule> newRules) {
        rules = List.copyOf(newRules);
        clearCache();
    }

    /** Forgets the cached choices (also when the tags were reloaded). */
    public static void clearCache() {
        CHOICES.clear();
    }

    public static List<MobDropRule> all() {
        return rules;
    }

    /** The rules of one file: one rule object or {@code {"rules": [...]}}. */
    public static DataResult<List<MobDropRule>> parseFile(ResourceLocation file, JsonElement json) {
        return RuleFiles.parseFile(MobDropRule.FILES, file, json);
    }

    /** The rule for the death of this mob, or null (nothing is rolled). */
    @Nullable
    public static MobDropRule select(LivingEntity victim) {
        if (rules.isEmpty()) {
            return null;
        }
        TypeChoice choice = CHOICES.computeIfAbsent(victim.getType(), MobDropRules::choose);
        if (choice.markerRules().isEmpty()) {
            return choice.best();
        }
        List<MobMarkers.Mark> marks = MobMarkers.marks(victim);
        if (!marks.isEmpty()) {
            for (MobDropRule rule : choice.markerRules()) {
                for (MobMarkers.Mark mark : marks) {
                    if (rule.markers().contains(mark.id())) {
                        return rule;
                    }
                }
            }
        }
        return choice.best();
    }

    /** The rule for a mob of this type without any mark (also for tests and the probe). */
    @Nullable
    public static MobDropRule selectByType(EntityType<?> type) {
        return rules.isEmpty() ? null : CHOICES.computeIfAbsent(type, MobDropRules::choose).best();
    }

    private static TypeChoice choose(EntityType<?> type) {
        ResourceLocation id = BuiltInRegistries.ENTITY_TYPE.getKey(type);
        MobDropRule best = null;
        int bestMatch = 0;
        for (MobDropRule rule : rules) {
            if (!rule.allows(type, id)) {
                continue;
            }
            int match = rule.entities().match(type, id);
            if (match == 0) {
                continue;
            }
            if (best == null || rule.priority() > best.priority()
                    || rule.priority() == best.priority() && (match > bestMatch
                    || match == bestMatch && ORDER.compare(rule, best) < 0)) {
                best = rule;
                bestMatch = match;
            }
        }
        // A marker match is more exact than any match by type: on equal priority every marker rule beats the type's rule.
        List<MobDropRule> markerRules = new ArrayList<>();
        for (MobDropRule rule : rules) {
            if (!rule.markers().isEmpty() && rule.allows(type, id) && (best == null || rule.priority() >= best.priority())) {
                markerRules.add(rule);
            }
        }
        markerRules.sort(ORDER);
        return new TypeChoice(best, List.copyOf(markerRules));
    }
}
