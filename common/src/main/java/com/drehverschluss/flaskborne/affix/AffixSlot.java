package com.drehverschluss.flaskborne.affix;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import java.util.Locale;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;
import org.jetbrains.annotations.Nullable;

/**
 * Where an affix sits on a flask: a prefix changes recovery and charges (concept 9.3), a suffix works in a window after
 * the sip (concept 9.4). A flask holds at most one of each.
 */
public enum AffixSlot implements StringRepresentable {
    PREFIX,
    SUFFIX;

    public static final Codec<AffixSlot> CODEC = StringRepresentable.fromEnum(AffixSlot::values);
    public static final StreamCodec<ByteBuf, AffixSlot> STREAM_CODEC =
            ByteBufCodecs.BOOL.map(suffix -> suffix ? SUFFIX : PREFIX, slot -> slot == SUFFIX);

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** {@code "prefix"} or {@code "suffix"} (case ignored), otherwise null. */
    @Nullable
    public static AffixSlot byName(@Nullable String name) {
        if (name == null) {
            return null;
        }
        for (AffixSlot slot : values()) {
            if (slot.getSerializedName().equalsIgnoreCase(name)) {
                return slot;
            }
        }
        return null;
    }
}
