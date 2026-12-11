package com.drehverschluss.flaskborne;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;

/**
 * NeoForge entry point for both sides. It also runs on a dedicated server (where the flask logic will live), so it
 * must never touch client classes; everything client-side belongs in {@link FlaskborneNeoForgeClient}.
 */
@Mod(Constants.MOD_ID)
public class FlaskborneNeoForge {
    public FlaskborneNeoForge(IEventBus modEventBus, ModContainer modContainer) {
    }
}
