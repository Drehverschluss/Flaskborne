package com.drehverschluss.flaskborne;

import com.drehverschluss.flaskborne.affix.FlaskAffixRecipe;
import com.drehverschluss.flaskborne.client.AffixTemplateModels;
import com.drehverschluss.flaskborne.client.FlaskHudLayer;
import com.drehverschluss.flaskborne.client.FlaskKeyMappings;
import com.drehverschluss.flaskborne.client.FlaskModels;
import com.drehverschluss.flaskborne.config.FlaskborneClientConfig;
import com.drehverschluss.flaskborne.config.FlaskborneServerConfig;
import com.drehverschluss.flaskborne.drink.ClientFlaskState;
import com.drehverschluss.flaskborne.flask.FlaskItem;
import com.drehverschluss.flaskborne.hud.FlaskTooltip;
import com.drehverschluss.flaskborne.recycle.FlaskMaterials;
import com.drehverschluss.flaskborne.recycle.FlaskQualityRecipe;
import com.drehverschluss.flaskborne.screen.FlaskborneMenuScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RecipesUpdatedEvent;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;

/**
 * NeoForge client entry point: models (flasks, affix templates with their color), drink keys, client config, the flask
 * HUD, the config screen of the mod list and the tooltip lines (key, affix details). This class is never loaded on a dedicated server.
 */
@Mod(value = Constants.MOD_ID, dist = Dist.CLIENT)
public class FlaskborneNeoForgeClient {
    public FlaskborneNeoForgeClient(IEventBus modEventBus, ModContainer modContainer) {
        FlaskborneClientConfig.load();
        FlaskModels.register(modEventBus);
        AffixTemplateModels.register(modEventBus);
        FlaskKeyMappings.register(modEventBus);
        FlaskHudLayer.register(modEventBus);
        FlaskItem.setTooltipHook(FlaskTooltip::append);
        // tooltip numbers ("25% of max Life (5)") for the local player
        FlaskItem.setTooltipPlayer(() -> Minecraft.getInstance().player);
        // affixes: Ctrl shows slot, name and range; names follow the client config only on the client thread (the
        // integrated server builds its texts with the affixes, like a dedicated one)
        FlaskItem.setAffixDetails(Screen::hasControlDown);
        FlaskItem.setAffixesInName(() -> !Minecraft.getInstance().isSameThread() || FlaskborneClientConfig.affixesInName());
        // the Tempered Bead tooltip shows step and maximum of the quality recipe the server sent
        NeoForge.EVENT_BUS.addListener(RecipesUpdatedEvent.class, e -> e.getRecipeManager()
                .getAllRecipesFor(RecipeType.SMITHING).stream()
                .map(RecipeHolder::value)
                .filter(FlaskQualityRecipe.class::isInstance)
                .map(FlaskQualityRecipe.class::cast)
                .findFirst()
                .ifPresent(r -> FlaskQualityRecipe.setShown(r.qualityStep(), r.maxQuality())));
        // the template tooltip names the material of the affix recipe the server sent (a pack may change it)
        NeoForge.EVENT_BUS.addListener(RecipesUpdatedEvent.class, e -> FlaskAffixRecipe.setShownAddition(e.getRecipeManager()
                .getAllRecipesFor(RecipeType.SMITHING).stream()
                .map(RecipeHolder::value)
                .filter(FlaskAffixRecipe.class::isInstance)
                .map(r -> ((FlaskAffixRecipe) r).addition().getItems())
                .filter(items -> items.length > 0 && !items[0].is(FlaskMaterials.temperedBead()))
                .<Component>map(items -> items[0].getHoverName())
                .findFirst()
                .orElse(null)));
        // mod list -> Config: "Edit layout" and "Settings" (no key of its own, concept 2.3)
        modContainer.registerExtensionPoint(IConfigScreenFactory.class, (container, parent) -> new FlaskborneMenuScreen(parent));
        NeoForge.EVENT_BUS.addListener(ClientPlayerNetworkEvent.LoggingOut.class, e -> {
            ClientFlaskState.clear();
            FlaskborneServerConfig.setClientOnePerEffect(false);
        });
    }
}
