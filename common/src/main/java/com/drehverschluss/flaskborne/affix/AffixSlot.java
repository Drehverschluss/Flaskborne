package com.drehverschluss.flaskborne.affix;

import com.mojang.serialization.Codec;
import java.util.Locale;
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
