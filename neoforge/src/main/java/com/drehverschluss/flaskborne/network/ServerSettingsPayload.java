package com.drehverschluss.flaskborne.network;

import com.drehverschluss.flaskborne.Constants;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * {@code flaskborne:server_settings}, server to one player on login and to everyone after {@code /flaskborne reload}:
 * the server config values the client needs itself. Only {@code flasks.onePerEffect}: the client checks
 * {@code canEquip} on its own while an item is dragged into a slot, and must refuse what the server refuses.
 */
public record ServerSettingsPayload(boolean onePerEffect) implements CustomPacketPayload {
    public static final Type<ServerSettingsPayload> TYPE = new Type<>(Constants.id("server_settings"));
    public static final StreamCodec<ByteBuf, ServerSettingsPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, ServerSettingsPayload::onePerEffect,
            ServerSettingsPayload::new);

    @Override
    public Type<ServerSettingsPayload> type() {
        return TYPE;
    }
}
