package com.drehverschluss.flaskborne;

import com.drehverschluss.flaskborne.client.FlaskKeyMappings;
import com.drehverschluss.flaskborne.client.FlaskModels;
import com.drehverschluss.flaskborne.config.FlaskborneServerConfig;
import com.drehverschluss.flaskborne.drink.ClientFlaskState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.common.NeoForge;

/** NeoForge client entry point (models, drink keys, later the HUD). This class is never loaded on a dedicated server. */
@Mod(value = Constants.MOD_ID, dist = Dist.CLIENT)
public class FlaskborneNeoForgeClient {
    public FlaskborneNeoForgeClient(IEventBus modEventBus, ModContainer modContainer) {
        FlaskModels.register(modEventBus);
        FlaskKeyMappings.register(modEventBus);
        NeoForge.EVENT_BUS.addListener(ClientPlayerNetworkEvent.LoggingOut.class, e -> {
            ClientFlaskState.clear();
            FlaskborneServerConfig.setClientOnePerEffect(false);
        });
    }
}
