package com.drehverschluss.flaskborne.network;

import com.drehverschluss.flaskborne.Constants;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** {@code flaskborne:drink}, client to server: drink from this slot (0 = slot 1). The server checks everything. */
public record DrinkPayload(int slot) implements CustomPacketPayload {
    public static final Type<DrinkPayload> TYPE = new Type<>(Constants.id("drink"));
    public static final StreamCodec<ByteBuf, DrinkPayload> STREAM_CODEC =
            ByteBufCodecs.VAR_INT.map(DrinkPayload::new, DrinkPayload::slot);

    @Override
    public Type<DrinkPayload> type() {
        return TYPE;
    }
}
