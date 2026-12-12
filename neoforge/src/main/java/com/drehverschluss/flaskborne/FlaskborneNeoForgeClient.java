package com.drehverschluss.flaskborne;

import com.drehverschluss.flaskborne.client.FlaskHudLayer;
import com.drehverschluss.flaskborne.client.FlaskKeyMappings;
import com.drehverschluss.flaskborne.client.FlaskModels;
import com.drehverschluss.flaskborne.config.FlaskborneClientConfig;
import com.drehverschluss.flaskborne.config.FlaskborneServerConfig;
import com.drehverschluss.flaskborne.drink.ClientFlaskState;
import com.drehverschluss.flaskborne.flask.FlaskItem;
import com.drehverschluss.flaskborne.hud.FlaskTooltip;
import com.drehverschluss.flaskborne.screen.FlaskborneMenuScreen;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;

/**
 * NeoForge client entry point: models, drink keys, client config, the flask HUD, the config screen of the mod list and
 * the tooltip line with the key. This class is never loaded on a dedicated server.
 */
@Mod(value = Constants.MOD_ID, dist = Dist.CLIENT)
public class FlaskborneNeoForgeClient {
    public FlaskborneNeoForgeClient(IEventBus modEventBus, ModContainer modContainer) {
        FlaskborneClientConfig.load();
        FlaskModels.register(modEventBus);
        FlaskKeyMappings.register(modEventBus);
        FlaskHudLayer.register(modEventBus);
        FlaskItem.setTooltipHook(FlaskTooltip::append);
        // mod list -> Config: "Edit layout" and "Settings" (no key of its own, concept 2.3)
        modContainer.registerExtensionPoint(IConfigScreenFactory.class, (container, parent) -> new FlaskborneMenuScreen(parent));
        NeoForge.EVENT_BUS.addListener(ClientPlayerNetworkEvent.LoggingOut.class, e -> {
            ClientFlaskState.clear();
            FlaskborneServerConfig.setClientOnePerEffect(false);
        });
    }
}
