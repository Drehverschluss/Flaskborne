package com.drehverschluss.flaskborne.event;

import com.drehverschluss.flaskborne.Constants;
import com.drehverschluss.flaskborne.loot.ChestLootRules;
import com.drehverschluss.flaskborne.loot.LegacyRolls;
import com.drehverschluss.flaskborne.loot.MobDropRules;
import com.drehverschluss.flaskborne.loot.RuleFiles;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import java.io.Reader;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.neoforged.neoforge.common.conditions.ICondition;

/**
 * Loads one kind of rule files on every data reload: the chest loot rules
 * ({@code data/<namespace>/flaskborne/chest_loot/<name>.json}) or the mob drop rules
 * ({@code data/<namespace>/flaskborne/mob_drops/<name>.json}). Files may carry {@code neoforge:conditions} (e.g.
 * {@code mod_loaded}); a file whose conditions fail is left out without a message. Broken JSON gets one WARN line from
 * Flaskborne (not vanilla's ERROR), the other files still load.
 */
public final class RuleFilesListener extends SimplePreparableReloadListener<Map<ResourceLocation, JsonElement>> {
    private final FileToIdConverter files;
    /** "chest loot", "mob drop" (for log lines). */
    private final String name;
    private final Function<Map<ResourceLocation, JsonElement>, RuleFiles.LoadResult> loader;
    /** The listener that runs last: loot tables and both kinds of rules are read by then. */
    private final boolean last;

    private RuleFilesListener(String directory, String name, Function<Map<ResourceLocation, JsonElement>, RuleFiles.LoadResult> loader,
                              boolean last) {
        this.files = FileToIdConverter.json(directory);
        this.name = name;
        this.loader = loader;
        this.last = last;
    }

    /** {@code data/<namespace>/flaskborne/chest_loot/*.json} */
    public static RuleFilesListener chestLoot() {
        return new RuleFilesListener("flaskborne/chest_loot", "chest loot", ChestLootRules::load, false);
    }

    /** {@code data/<namespace>/flaskborne/mob_drops/*.json} */
    public static RuleFilesListener mobDrops() {
        return new RuleFilesListener("flaskborne/mob_drops", "mob drop", MobDropRules::load, true);
    }

    private String capitalized() {
        return Character.toUpperCase(name.charAt(0)) + name.substring(1);
    }

    /** File id -> JSON; a file that is not valid JSON is left out (already warned). */
    @Override
    protected Map<ResourceLocation, JsonElement> prepare(ResourceManager manager, ProfilerFiller profiler) {
        Map<ResourceLocation, JsonElement> out = new HashMap<>();
        for (Map.Entry<ResourceLocation, Resource> entry : files.listMatchingResources(manager).entrySet()) {
            ResourceLocation id = files.fileToId(entry.getKey());
            try (Reader reader = entry.getValue().openAsReader()) {
                out.put(id, JsonParser.parseReader(reader));
            } catch (Exception e) {
                Constants.LOG.warn("{} rule file {} (pack {}) is not valid JSON and was left out: {}", capitalized(), id,
                        entry.getValue().sourcePackId(), e.getMessage());
            }
        }
        return out;
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> found, ResourceManager manager, ProfilerFiller profiler) {
        Map<ResourceLocation, JsonElement> active = new HashMap<>();
        var ops = makeConditionalOps();
        found.forEach((id, json) -> {
            try {
                if (ICondition.conditionsMatched(ops, json)) {
                    active.put(id, json);
                }
            } catch (RuntimeException e) {
                Constants.LOG.warn("{} rule file {} has invalid conditions and was left out: {}", capitalized(), id, e.getMessage());
            }
        });
        RuleFiles.LoadResult result = loader.apply(active);
        Constants.LOG.info("Loaded {} {} rule(s) from {} file(s) ({} left out by conditions, {} invalid)",
                result.rules(), name, result.files(), found.size() - active.size(), result.broken());
        if (last) {
            LegacyRolls.report();
        }
    }
}
