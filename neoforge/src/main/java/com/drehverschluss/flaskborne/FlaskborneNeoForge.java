package com.drehverschluss.flaskborne;

import com.drehverschluss.flaskborne.command.FlaskborneCommand;
import com.drehverschluss.flaskborne.compat.apotheosis.ApotheosisMarker;
import com.drehverschluss.flaskborne.compat.brutalbosses.BrutalBossesMarker;
import com.drehverschluss.flaskborne.compat.raritycore.RarityCoreCompat;
import com.drehverschluss.flaskborne.curios.FlaskCurio;
import com.drehverschluss.flaskborne.event.FlaskAffixEvents;
import com.drehverschluss.flaskborne.event.FlaskChargeEvents;
import com.drehverschluss.flaskborne.event.FlaskDrinkEvents;
import com.drehverschluss.flaskborne.event.FlaskServerEvents;
import com.drehverschluss.flaskborne.event.MobDropEvents;
import com.drehverschluss.flaskborne.network.FlaskNetwork;
import com.drehverschluss.flaskborne.platform.Services;
import com.drehverschluss.flaskborne.registry.FlaskborneRegistries;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;

/**
 * NeoForge entry point for both sides. It also runs on a dedicated server (where the flask logic lives), so it
 * must never touch client classes; everything client-side belongs in {@link FlaskborneNeoForgeClient}.
 */
@Mod(Constants.MOD_ID)
public class FlaskborneNeoForge {
    public FlaskborneNeoForge(IEventBus modEventBus, ModContainer modContainer) {
        FlaskborneRegistries.register(modEventBus);
        FlaskNetwork.register(modEventBus);
        modEventBus.addListener(FMLCommonSetupEvent.class, e -> e.enqueueWork(FlaskCurio::register));
        FlaskServerEvents.register();
        FlaskDrinkEvents.register();
        FlaskAffixEvents.register();
        FlaskChargeEvents.register();
        MobDropEvents.register();
        FlaskborneCommand.register();
        if (Services.PLATFORM.isModLoaded("raritycore")) {
            // optional: RarityCore's tier follows the item rarity of the flasks (reflection only, no compile dependency)
            RarityCoreCompat.init();
        }
        // optional: bosses without a type of their own count as bosses/minibosses for the charges (concept 9.7)
        if (Services.PLATFORM.isModLoaded("apotheosis")) {
            ApotheosisMarker.register();
        }
        if (Services.PLATFORM.isModLoaded("brutalbosses")) {
            BrutalBossesMarker.register();
        }
    }
}
