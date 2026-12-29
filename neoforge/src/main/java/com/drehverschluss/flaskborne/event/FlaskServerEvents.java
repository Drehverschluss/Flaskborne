package com.drehverschluss.flaskborne.event;

import com.drehverschluss.flaskborne.Constants;
import com.drehverschluss.flaskborne.affix.AffixComponents;
import com.drehverschluss.flaskborne.affix.AffixDefinition;
import com.drehverschluss.flaskborne.config.FlaskborneServerConfig;
import com.drehverschluss.flaskborne.drink.FlaskRecoveries;
import com.drehverschluss.flaskborne.drink.RecoveryDisplay;
import com.drehverschluss.flaskborne.flask.FlaskComponents;
import com.drehverschluss.flaskborne.flask.FlaskDefinition;
import com.drehverschluss.flaskborne.flask.Flasks;
import com.drehverschluss.flaskborne.platform.NeoForgeManaBridge;
import com.drehverschluss.flaskborne.platform.Services;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.event.entity.player.PlayerContainerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;

/**
 * Server start and login: the server config is read, the loaded flask definitions and the flask slots of a player are
 * checked, and the player gets the settings the client needs ({@code flaskborne:server_settings}).
 */
public final class FlaskServerEvents {
    /** Slots the mod's own slot files ask for (curios/slots/flask.json and accessories/slot/flask.json). */
    static final int DEFAULT_SLOTS = 2;

    private FlaskServerEvents() {}

    public static void register() {
        // chest loot rules: data/<namespace>/flaskborne/chest_loot/*.json, mob drop rules: .../mob_drops/*.json
        NeoForge.EVENT_BUS.addListener(AddReloadListenerEvent.class, e -> {
            e.addListener(RuleFilesListener.chestLoot());
            e.addListener(RuleFilesListener.mobDrops());
        });
        NeoForge.EVENT_BUS.addListener(ServerAboutToStartEvent.class, e -> {
            FlaskborneServerConfig.load();
            checkDefinitions(e.getServer());
            checkAffixes(e.getServer());
        });
        NeoForge.EVENT_BUS.addListener(PlayerEvent.PlayerLoggedInEvent.class, e -> {
            if (e.getEntity() instanceof ServerPlayer player) {
                checkSlots(player);
                sendSettings(player);
                // the running effects are not saved, the display effect is: it goes
                RecoveryDisplay.removeAll(player);
            }
        });
        // rarity by definition (phase 6.5) for the stored results of recipes (JEI shows them, e.g. a pack's recipe of a
        // tier 2 flask): recipes are read while a world loads, before the flask definitions can be looked up
        NeoForge.EVENT_BUS.addListener(ServerStartedEvent.class, e -> alignRecipeResults(e.getServer()));
        // last: bridges between mana mods have decided by now what they connect
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, ServerStartedEvent.class, e -> NeoForgeManaBridge.logPools());
        NeoForge.EVENT_BUS.addListener(OnDatapackSyncEvent.class, e -> {
            if (e.getPlayer() == null) {
                alignRecipeResults(e.getPlayerList().getServer());
            }
        });
        // rarity by definition (phase 6.5) for flasks in chests and other containers: stacks that never went through a
        // copy (loot with minecraft:set_components, /item replace) are aligned when a player opens the container
        NeoForge.EVENT_BUS.addListener(PlayerContainerEvent.Open.class, e -> {
            if (e.getEntity() instanceof ServerPlayer player) {
                for (Slot slot : e.getContainer().slots) {
                    Flasks.alignRarity(player.registryAccess(), slot.getItem());
                }
            }
        });
    }

    /** Gives the stored flask results of all recipes the rarity of their definition; returns how many were changed. */
    static int alignRecipeResults(MinecraftServer server) {
        int changed = 0;
        for (RecipeHolder<?> holder : server.getRecipeManager().getRecipes()) {
            try {
                ItemStack result = holder.value().getResultItem(server.registryAccess());
                if (Flasks.alignRarity(server.registryAccess(), result)) {
                    changed++;
                }
            } catch (RuntimeException e) {
                // a recipe of another mod that cannot give its result without a real input: not a flask recipe
            }
        }
        if (changed > 0) {
            Constants.LOG.debug("Rarity of {} flask recipe result(s) set by definition", changed);
        }
        return changed;
    }

    /** The server config values the client needs itself, to one player. */
    public static void sendSettings(ServerPlayer player) {
        Services.NETWORK.sendServerSettings(player, FlaskborneServerConfig.onePerEffect(false));
    }

    /** After {@code /flaskborne reload}: the settings to every player. */
    public static void sendSettingsToAll(MinecraftServer server) {
        server.getPlayerList().getPlayers().forEach(player -> {
            sendSettings(player);
            // display.mobEffect may be off now
            RecoveryDisplay.afterChange(player, FlaskRecoveries.of(player));
        });
    }

    /** One WARN line per invalid definition; such a flask shows as "Unknown Flask" and is never changed. */
    static void checkDefinitions(MinecraftServer server) {
        var registry = server.registryAccess().registry(FlaskComponents.REGISTRY);
        if (registry.isEmpty()) {
            Constants.LOG.error("Flask definition registry {} is missing", FlaskComponents.REGISTRY.location());
            return;
        }
        int invalid = 0;
        for (Holder.Reference<FlaskDefinition> holder : registry.get().holders().toList()) {
            List<String> problems = holder.value().problems();
            if (!problems.isEmpty()) {
                invalid++;
                Constants.LOG.warn("Flask definition {} is invalid, flasks of it count as unknown: {}",
                        holder.key().location(), String.join("; ", problems));
            }
            for (String warning : holder.value().warnings()) {
                Constants.LOG.warn("Flask definition {}: {}", holder.key().location(), warning);
            }
        }
        Constants.LOG.info("Loaded {} flask definitions ({} invalid)", registry.get().size(), invalid);
    }

    /**
     * One WARN line per invalid affix file (concept 9.9): it stays in the registry, is never drawn and does nothing on a
     * flask. INFO with the totals.
     */
    static void checkAffixes(MinecraftServer server) {
        var registry = server.registryAccess().registry(AffixComponents.REGISTRY);
        if (registry.isEmpty()) {
            Constants.LOG.error("Affix registry {} is missing", AffixComponents.REGISTRY.location());
            return;
        }
        int invalid = 0;
        int drawable = 0;
        for (Holder.Reference<AffixDefinition> holder : registry.get().holders().toList()) {
            List<String> problems = holder.value().problems();
            if (!problems.isEmpty()) {
                invalid++;
                Constants.LOG.warn("Affix {} is invalid, it is never drawn and does nothing on a flask: {}",
                        holder.key().location(), String.join("; ", problems));
            } else if (holder.value().drawable()) {
                drawable++;
            }
        }
        Constants.LOG.info("Loaded {} affixes ({} invalid, {} drawable)", registry.get().size(), invalid, drawable);
    }

    /**
     * INFO with the number of flask slots once per login, WARN at 0 slots and below the default. The number the
     * datapacks ask for cannot be read cleanly (with the Accessories compat layer Curios only reports the Accessories
     * size, the raw Curios size sits in internal classes), so the WARN compares with the mod's default of 2.
     */
    static void checkSlots(ServerPlayer player) {
        int slots = Services.SLOTS.count(player);
        Constants.LOG.info("Flask slots of {}: {}", player.getGameProfile().getName(), slots);
        if (slots == 0) {
            Constants.LOG.warn("{} has no flask slot. Check the slot files data/<namespace>/curios/slots/flask.json, "
                    + "data/<namespace>/curios/entities/flask.json (player listed directly, no entity tag) and, with "
                    + "Accessories, data/<namespace>/accessories/slot/flask.json", player.getGameProfile().getName());
        } else if (slots < DEFAULT_SLOTS) {
            boolean accessoriesFile = Services.PLATFORM.isModLoaded("accessories") && !player.server.getResourceManager()
                    .listResources("accessories/slot", rl -> rl.getPath().equals("accessories/slot/flask.json")).isEmpty();
            String hint = Services.PLATFORM.isModLoaded("accessories") && !accessoriesFile
                    ? " Accessories is installed but no datapack has accessories/slot/flask.json: without it the slot gets only 1 slot."
                    : "";
            Constants.LOG.warn("{} has {} flask slot(s), fewer than the default {}.{} If your pack sets fewer slots on "
                    + "purpose, ignore this line.", player.getGameProfile().getName(), slots, DEFAULT_SLOTS, hint);
        }
    }
}
