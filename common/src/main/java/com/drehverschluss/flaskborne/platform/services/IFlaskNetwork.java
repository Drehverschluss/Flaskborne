package com.drehverschluss.flaskborne.platform.services;

import com.drehverschluss.flaskborne.drink.DrinkResult;
import com.drehverschluss.flaskborne.drink.SlotTiming;
import java.util.Collection;
import net.minecraft.server.level.ServerPlayer;

/** Sending the packets of Flaskborne. Receiving is registered by the loader. */
public interface IFlaskNetwork {
    /** Client: ask the server to drink from a slot ({@code flaskborne:drink}, 0 = slot 1). */
    void sendDrink(int slot);

    /** Server: tell the drinking player what became of the sip ({@code flaskborne:drink_result}). */
    void sendDrinkResult(ServerPlayer player, int slot, DrinkResult result);

    /**
     * Server: the running effects over time of this player, one entry per slot with a running effect; slots not in
     * the list have none ({@code flaskborne:recovery_timings}). Sent when an effect starts or ends.
     */
    void sendTimings(ServerPlayer player, Collection<SlotTiming> timings);

    /**
     * Server: the server config values the client needs itself ({@code flaskborne:server_settings}); on login and after
     * {@code /flaskborne reload}. Only {@code flasks.onePerEffect} (slot checks while dragging run on the client too).
     */
    void sendServerSettings(ServerPlayer player, boolean onePerEffect);
}
