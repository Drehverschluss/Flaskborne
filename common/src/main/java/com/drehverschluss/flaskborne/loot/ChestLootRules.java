package com.drehverschluss.flaskborne.loot;

import com.drehverschluss.flaskborne.Constants;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

/**
 * The loaded chest loot rules ({@code data/<namespace>/flaskborne/chest_loot/<name>.json}). Every file adds its rules:
 * files of several packs complement each other; a file with the same id in a pack higher up replaces the lower one
 * (that is how a pack changes or switches off one of Flaskborne's own files, e.g. with {@code {"rules": []}}). A file is
 * one rule object or {@code {"rules": [ ... ]}}. A broken file gets one WARN line and is left out, the rest loads.
 */
public final class ChestLootRules {
    /** Placeholder source of a rule that was not loaded from a file. */
    static final ResourceLocation UNSET = Constants.id("unset");

    private static volatile List<ChestLootRule> rules = List.of();
    private record Choice(ResourceLocation table, boolean chest, ResourceLocation dimension) {}
    private static final Map<Choice, Optional<ChestLootRule>> CHOICES = new ConcurrentHashMap<>();

    private ChestLootRules() {}

    /** What a reload brought. */
    public record LoadResult(int files, int rules, int broken) {}

    /**
     * Replaces all rules with the ones in {@code files} (file id -> JSON; files whose conditions failed are left out by the
     * loader). Returns the counts for the log.
     */
    public static LoadResult load(Map<ResourceLocation, JsonElement> files) {
        List<ChestLootRule> loaded = new ArrayList<>();
        int broken = 0;
        for (Map.Entry<ResourceLocation, JsonElement> file : new TreeMap<>(files).entrySet()) {
            DataResult<List<ChestLootRule>> result = parseFile(file.getKey(), file.getValue());
            Optional<List<ChestLootRule>> ok = result.result();
            if (ok.isPresent()) {
                loaded.addAll(ok.get());
            } else {
                broken++;
                Constants.LOG.warn("Chest loot rule file {} is invalid and was left out: {}", file.getKey(),
                        result.error().map(DataResult.Error::message).orElse("?"));
            }
        }
        set(loaded);
        return new LoadResult(files.size(), loaded.size(), broken);
    }

    /** Sets the rules (also for tests) and forgets the cached choices. */
    public static void set(List<ChestLootRule> newRules) {
        rules = List.copyOf(newRules);
        CHOICES.clear();
        ChestLoot.clearCache();
    }

    public static List<ChestLootRule> all() {
        return rules;
    }

    /** The rules of one file: one rule object or {@code {"rules": [...]}}. */
    public static DataResult<List<ChestLootRule>> parseFile(ResourceLocation file, JsonElement json) {
        if (!json.isJsonObject()) {
            return DataResult.error(() -> "not a JSON object");
        }
        JsonObject object = json.getAsJsonObject();
        List<JsonElement> entries = new ArrayList<>();
        if (object.has("rules")) {
            if (!object.get("rules").isJsonArray()) {
                return DataResult.error(() -> "'rules' is not a list");
            }
            object.getAsJsonArray("rules").forEach(entries::add);
        } else {
            entries.add(object);
        }
        List<ChestLootRule> out = new ArrayList<>();
        for (int i = 0; i < entries.size(); i++) {
            JsonElement entry = entries.get(i);
            String where = entries.size() > 1 || object.has("rules") ? "rule " + (i + 1) + ": " : "";
            DataResult<ChestLootRule> rule = ChestLootRule.CODEC.parse(JsonOps.INSTANCE, entry);
            if (rule.error().isPresent()) {
                String message = rule.error().get().message();
                return DataResult.error(() -> where + message);
            }
            unknownKeys(file, where, entry);
            out.add(rule.getOrThrow().at(file, i));
        }
        return DataResult.success(out);
    }

    /** One WARN line for keys a rule does not know (most likely typos); the rule still loads. */
    private static void unknownKeys(ResourceLocation file, String where, JsonElement entry) {
        if (!entry.isJsonObject()) {
            return;
        }
        TreeSet<String> unknown = new TreeSet<>();
        for (String key : entry.getAsJsonObject().keySet()) {
            if (!ChestLootRule.KEYS.contains(key) && !key.contains(":") && !key.equals("rules")) {
                unknown.add(key);
            }
        }
        if (!unknown.isEmpty()) {
            Constants.LOG.warn("Chest loot rule file {}: {}unknown key(s) {} ignored (known: {})", file, where, unknown,
                    new TreeSet<>(ChestLootRule.KEYS));
        }
    }

    /** Sort order among matching rules: priority, then how exact the match is, then file id and position. */
    private static final Comparator<ChestLootRule> TIE_BREAK = Comparator
            .comparing((ChestLootRule r) -> r.source().toString())
            .thenComparingInt(ChestLootRule::index);

    /**
     * The rule for a loot table: among the matching rules the one with the highest {@code priority}; on equal priority
     * the more exact match wins (listed in {@code tables} before {@code patterns} before {@code any_chest}), then the file
     * id that sorts first. Null = no rule (nothing is added).
     */
    @Nullable
    public static ChestLootRule select(ResourceLocation table, boolean chest, ResourceLocation dimension) {
        return CHOICES.computeIfAbsent(new Choice(table, chest, dimension), c -> Optional.ofNullable(choose(c))).orElse(null);
    }

    @Nullable
    private static ChestLootRule choose(Choice c) {
        ChestLootRule best = null;
        int bestMatch = 0;
        for (ChestLootRule rule : rules) {
            int match = rule.match(c.table(), c.chest(), c.dimension());
            if (match == 0) {
                continue;
            }
            if (best == null || rule.priority() > best.priority()
                    || rule.priority() == best.priority() && (match > bestMatch
                    || match == bestMatch && TIE_BREAK.compare(rule, best) < 0)) {
                best = rule;
                bestMatch = match;
            }
        }
        return best;
    }
}
