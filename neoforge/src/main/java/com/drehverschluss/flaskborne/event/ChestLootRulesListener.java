package com.drehverschluss.flaskborne.event;

import com.drehverschluss.flaskborne.Constants;
import com.drehverschluss.flaskborne.loot.ChestLootRules;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import java.io.Reader;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.neoforged.neoforge.common.conditions.ICondition;

/**
 * Loads the chest loot rules ({@code data/<namespace>/flaskborne/chest_loot/<name>.json}) on every data reload. Files
 * may carry {@code neoforge:conditions} (e.g. {@code mod_loaded}); a file whose conditions fail is left out without a
 * message. Broken JSON gets one WARN line from Flaskborne (not vanilla's ERROR), the other files still load.
 */
public final class ChestLootRulesListener extends SimplePreparableReloadListener<Map<ResourceLocation, JsonElement>> {
    private static final FileToIdConverter FILES = FileToIdConverter.json("flaskborne/chest_loot");

    /** File id -> JSON, or null for a file that is not valid JSON (already warned). */
    @Override
    protected Map<ResourceLocation, JsonElement> prepare(ResourceManager manager, ProfilerFiller profiler) {
        Map<ResourceLocation, JsonElement> out = new HashMap<>();
        for (Map.Entry<ResourceLocation, Resource> entry : FILES.listMatchingResources(manager).entrySet()) {
            ResourceLocation id = FILES.fileToId(entry.getKey());
            try (Reader reader = entry.getValue().openAsReader()) {
                out.put(id, JsonParser.parseReader(reader));
            } catch (Exception e) {
                Constants.LOG.warn("Chest loot rule file {} (pack {}) is not valid JSON and was left out: {}", id,
                        entry.getValue().sourcePackId(), e.getMessage());
            }
        }
        return out;
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
        Map<ResourceLocation, JsonElement> active = new HashMap<>();
        var ops = makeConditionalOps();
        files.forEach((id, json) -> {
            try {
                if (ICondition.conditionsMatched(ops, json)) {
                    active.put(id, json);
                }
            } catch (RuntimeException e) {
                Constants.LOG.warn("Chest loot rule file {} has invalid conditions and was left out: {}", id, e.getMessage());
            }
        });
        ChestLootRules.LoadResult result = ChestLootRules.load(active);
        Constants.LOG.info("Loaded {} chest loot rule(s) from {} file(s) ({} left out by conditions, {} invalid)",
                result.rules(), result.files(), files.size() - active.size(), result.broken());
    }
}
