package com.drehverschluss.flaskborne.network;

import com.drehverschluss.flaskborne.Constants;
import com.drehverschluss.flaskborne.drink.DrinkResult;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** {@code flaskborne:drink_result}, server to the drinking client only: what became of the sip. */
public record DrinkResultPayload(int slot, DrinkResult result) implements CustomPacketPayload {
    public static final Type<DrinkResultPayload> TYPE = new Type<>(Constants.id("drink_result"));
    public static final StreamCodec<ByteBuf, DrinkResultPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, DrinkResultPayload::slot,
            ByteBufCodecs.VAR_INT.map(DrinkResult::byId, DrinkResult::ordinal), DrinkResultPayload::result,
            DrinkResultPayload::new);

    @Override
    public Type<DrinkResultPayload> type() {
        return TYPE;
    }
}
