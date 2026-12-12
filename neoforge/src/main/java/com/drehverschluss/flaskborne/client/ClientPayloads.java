package com.drehverschluss.flaskborne.client;

import com.drehverschluss.flaskborne.Constants;
import com.drehverschluss.flaskborne.config.FlaskborneClientConfig;
import com.drehverschluss.flaskborne.config.FlaskborneServerConfig;
import com.drehverschluss.flaskborne.drink.ClientFlaskState;
import com.drehverschluss.flaskborne.drink.DrinkResult;
import com.drehverschluss.flaskborne.drink.FlaskFeedbackListeners;
import com.drehverschluss.flaskborne.drink.FlaskSounds;
import com.drehverschluss.flaskborne.network.DrinkResultPayload;
import com.drehverschluss.flaskborne.network.RecoveryTimingsPayload;
import com.drehverschluss.flaskborne.network.ServerSettingsPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

/** Client side of the Flaskborne packets. Only called on a client (the server never receives these packets). */
public final class ClientPayloads {
    private ClientPayloads() {}

    public static void onDrinkResult(DrinkResultPayload payload) {
        Constants.LOG.debug("Drink result slot {}: {}", payload.slot() + 1, payload.result());
        if (payload.result() != DrinkResult.DRUNK) {
            playEmpty();
        }
        FlaskFeedbackListeners.fire(payload.slot(), payload.result());
    }

    public static void onTimings(RecoveryTimingsPayload payload) {
        ClientFlaskState.setTimings(payload.timings());
    }

    /** The server's settings the client needs itself (onePerEffect for the slot checks while dragging). */
    public static void onServerSettings(ServerSettingsPayload payload) {
        Constants.LOG.debug("Server settings: onePerEffect={}", payload.onePerEffect());
        FlaskborneServerConfig.setClientOnePerEffect(payload.onePerEffect());
    }

    /** The "empty" sound, only for this player ({@code sound.emptySlot}). */
    static void playEmpty() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null && FlaskborneClientConfig.emptySlotSound()) {
            player.playSound(FlaskSounds.EMPTY, 1.0F, 1.0F);
        }
    }
}
