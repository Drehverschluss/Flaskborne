package com.drehverschluss.flaskborne.platform;

import com.drehverschluss.flaskborne.drink.DrinkResult;
import com.drehverschluss.flaskborne.drink.SlotTiming;
import com.drehverschluss.flaskborne.network.DrinkPayload;
import com.drehverschluss.flaskborne.network.DrinkResultPayload;
import com.drehverschluss.flaskborne.network.RecoveryTimingsPayload;
import com.drehverschluss.flaskborne.network.ServerSettingsPayload;
import com.drehverschluss.flaskborne.platform.services.IFlaskNetwork;
import java.util.Collection;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

public class NeoForgeFlaskNetwork implements IFlaskNetwork {
    @Override
    public void sendDrink(int slot) {
        PacketDistributor.sendToServer(new DrinkPayload(slot));
    }

    @Override
    public void sendDrinkResult(ServerPlayer player, int slot, DrinkResult result) {
        PacketDistributor.sendToPlayer(player, new DrinkResultPayload(slot, result));
    }

    @Override
    public void sendTimings(ServerPlayer player, Collection<SlotTiming> timings) {
        PacketDistributor.sendToPlayer(player, new RecoveryTimingsPayload(List.copyOf(timings)));
    }

    @Override
    public void sendServerSettings(ServerPlayer player, boolean onePerEffect) {
        PacketDistributor.sendToPlayer(player, new ServerSettingsPayload(onePerEffect));
    }
}
