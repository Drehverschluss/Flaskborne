package com.drehverschluss.flaskborne.network;

import com.drehverschluss.flaskborne.Constants;
import com.drehverschluss.flaskborne.client.ClientPayloads;
import com.drehverschluss.flaskborne.drink.DrinkResult;
import com.drehverschluss.flaskborne.drink.FlaskDrinking;
import com.drehverschluss.flaskborne.drink.FlaskRecoveries;
import com.drehverschluss.flaskborne.registry.FlaskborneRegistries;
import com.drehverschluss.flaskborne.event.FlaskDrinkEvents;
import com.drehverschluss.flaskborne.platform.Services;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * Registration of the packets and the server side of {@code flaskborne:drink}. Handlers run on the main thread
 * (NeoForge 21.1 default). The client handlers sit in {@link ClientPayloads}, called only on a client.
 */
public final class FlaskNetwork {
    /** Version text of the Flaskborne packets: client and server must agree, else the client cannot join. */
    public static final String VERSION = "1";

    private FlaskNetwork() {}

    public static void register(IEventBus modBus) {
        modBus.addListener(RegisterPayloadHandlersEvent.class, e -> {
            PayloadRegistrar registrar = e.registrar(VERSION);
            registrar.playToServer(DrinkPayload.TYPE, DrinkPayload.STREAM_CODEC, FlaskNetwork::onDrink);
            registrar.playToClient(DrinkResultPayload.TYPE, DrinkResultPayload.STREAM_CODEC,
                    (payload, context) -> ClientPayloads.onDrinkResult(payload));
            registrar.playToClient(RecoveryTimingsPayload.TYPE, RecoveryTimingsPayload.STREAM_CODEC,
                    (payload, context) -> ClientPayloads.onTimings(payload));
            registrar.playToClient(ServerSettingsPayload.TYPE, ServerSettingsPayload.STREAM_CODEC,
                    (payload, context) -> ClientPayloads.onServerSettings(payload));
        });
    }

    private static void onDrink(DrinkPayload payload, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player)) {
            return;
        }
        FlaskRecoveries recoveries = player.getData(FlaskborneRegistries.RECOVERIES);
        DrinkResult result = FlaskDrinking.drink(player, payload.slot(), recoveries);
        if (result == null) {
            return;
        }
        Constants.LOG.debug("{} drinks slot {}: {}", player.getGameProfile().getName(), payload.slot() + 1, result);
        Services.NETWORK.sendDrinkResult(player, payload.slot(), result);
        FlaskDrinkEvents.sendTimingsIfChanged(player, recoveries);
    }
}
