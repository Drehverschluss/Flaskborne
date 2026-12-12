package com.drehverschluss.flaskborne;

import com.drehverschluss.flaskborne.client.FlaskModels;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;

/** NeoForge client entry point (models, later keys and HUD). This class is never loaded on a dedicated server. */
@Mod(value = Constants.MOD_ID, dist = Dist.CLIENT)
public class FlaskborneNeoForgeClient {
    public FlaskborneNeoForgeClient(IEventBus modEventBus, ModContainer modContainer) {
        FlaskModels.register(modEventBus);
    }
}
