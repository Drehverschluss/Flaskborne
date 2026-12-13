package com.drehverschluss.flaskborne.network;

import com.drehverschluss.flaskborne.Constants;
import com.drehverschluss.flaskborne.drink.SlotTiming;
import io.netty.buffer.ByteBuf;
import java.util.List;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * {@code flaskborne:recovery_timings}, server to one client: per slot with a running effect over time or an effect window
 * the end (game time) and full duration of both (0 for the part that does not run); slots not in the list have none.
 * Sent when an effect or window starts or ends.
 */
public record RecoveryTimingsPayload(List<SlotTiming> timings) implements CustomPacketPayload {
    /** More slots than this are never sent (guard for the list size). */
    static final int MAX_SLOTS = 64;
    public static final Type<RecoveryTimingsPayload> TYPE = new Type<>(Constants.id("recovery_timings"));
    private static final StreamCodec<ByteBuf, SlotTiming> TIMING = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, SlotTiming::slot,
            ByteBufCodecs.VAR_LONG, SlotTiming::endTick,
            ByteBufCodecs.VAR_INT, SlotTiming::totalTicks,
            ByteBufCodecs.VAR_LONG, SlotTiming::windowEnd,
            ByteBufCodecs.VAR_INT, SlotTiming::windowTicks,
            SlotTiming::new);
    public static final StreamCodec<ByteBuf, RecoveryTimingsPayload> STREAM_CODEC =
            TIMING.apply(ByteBufCodecs.list(MAX_SLOTS)).map(RecoveryTimingsPayload::new, RecoveryTimingsPayload::timings);

    @Override
    public Type<RecoveryTimingsPayload> type() {
        return TYPE;
    }
}
