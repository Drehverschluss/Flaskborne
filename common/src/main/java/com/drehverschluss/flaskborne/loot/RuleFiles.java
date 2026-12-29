package com.drehverschluss.flaskborne.loot;

import com.drehverschluss.flaskborne.Constants;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import net.minecraft.resources.ResourceLocation;

/**
 * Reading rule files ({@code chest_loot}, {@code mob_drops}): a file is one rule object or {@code {"rules": [ ... ]}}.
 * A broken file gets one WARN line and is left out, the rest loads; unknown keys (also inside the result objects) get a
 * WARN line and are ignored.
 */
public final class RuleFiles {
    private RuleFiles() {}

    /** What a reload brought. */
    public record LoadResult(int files, int rules, int broken) {}

    /** Places a parsed rule: the file it comes from and its position there. */
    @FunctionalInterface
    public interface Placer<R> {
        R at(R rule, ResourceLocation file, int index);
    }

    /** How one kind of rule is read. */
    public record Kind<R>(String name, Codec<R> codec, Set<String> keys, Placer<R> placer) {}

    /** All rules of {@code files} (sorted by file id) and the counts for the log. */
    public static <R> LoadResult load(Kind<R> kind, Map<ResourceLocation, JsonElement> files, List<R> into) {
        int broken = 0;
        for (Map.Entry<ResourceLocation, JsonElement> file : new TreeMap<>(files).entrySet()) {
            DataResult<List<R>> result = parseFile(kind, file.getKey(), file.getValue());
            Optional<List<R>> ok = result.result();
            if (ok.isPresent()) {
                into.addAll(ok.get());
            } else {
                broken++;
                Constants.LOG.warn("{} rule file {} is invalid and was left out: {}", capitalized(kind.name()), file.getKey(),
                        result.error().map(DataResult.Error::message).orElse("?"));
            }
        }
        return new LoadResult(files.size(), into.size(), broken);
    }

    /** The rules of one file: one rule object or {@code {"rules": [...]}}. */
    public static <R> DataResult<List<R>> parseFile(Kind<R> kind, ResourceLocation file, JsonElement json) {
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
        List<R> out = new ArrayList<>();
        for (int i = 0; i < entries.size(); i++) {
            JsonElement entry = entries.get(i);
            String where = entries.size() > 1 || object.has("rules") ? "rule " + (i + 1) + ": " : "";
            DataResult<R> rule = kind.codec().parse(JsonOps.INSTANCE, entry);
            if (rule.error().isPresent()) {
                String message = rule.error().get().message();
                return DataResult.error(() -> where + message);
            }
            unknownKeys(kind, file, where, entry);
            if (hasLegacyRolls(entry)) {
                LegacyRolls.seen();
            }
            out.add(kind.placer().at(rule.getOrThrow(), file, i));
        }
        return DataResult.success(out);
    }

    /** Does the rule still have {@code templates.roll_min} or {@code roll_max} from 0.2.0 (ignored)? */
    private static boolean hasLegacyRolls(JsonElement entry) {
        return entry.isJsonObject() && entry.getAsJsonObject().get("templates") instanceof JsonObject templates
                && (templates.has("roll_min") || templates.has("roll_max"));
    }

    /** One WARN line for keys a rule does not know (most likely typos); the rule still loads. */
    private static void unknownKeys(Kind<?> kind, ResourceLocation file, String where, JsonElement entry) {
        if (!entry.isJsonObject()) {
            return;
        }
        JsonObject object = entry.getAsJsonObject();
        TreeSet<String> unknown = new TreeSet<>();
        for (String key : object.keySet()) {
            if (!kind.keys().contains(key) && !key.contains(":") && !key.equals("rules")) {
                unknown.add(key);
            }
        }
        for (Map.Entry<String, Set<String>> result : LootRolls.RESULT_KEYS.entrySet()) {
            if (kind.keys().contains(result.getKey()) && object.has(result.getKey()) && object.get(result.getKey()).isJsonObject()) {
                for (String key : object.getAsJsonObject(result.getKey()).keySet()) {
                    if (!result.getValue().contains(key)) {
                        unknown.add(result.getKey() + "." + key);
                    }
                }
            }
        }
        if (!unknown.isEmpty()) {
            Constants.LOG.warn("{} rule file {}: {}unknown key(s) {} ignored (known: {})", capitalized(kind.name()), file, where,
                    unknown, new TreeSet<>(kind.keys()));
        }
    }

    private static String capitalized(String name) {
        return name.isEmpty() ? name : Character.toUpperCase(name.charAt(0)) + name.substring(1);
    }
}
