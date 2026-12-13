package com.drehverschluss.flaskborne.drink;

import com.drehverschluss.flaskborne.affix.AffixDefinition;
import net.minecraft.resources.ResourceKey;

/**
 * The effect window of one suffix (concept 9.4, phase 8 report 5.1): opened by a sip from a flask whose suffix works, the
 * suffix acts until {@link #endTick}. One window per suffix id and player; a new sip with the same suffix makes it end at
 * the later of both ends and keeps the higher value (values never add up). Server only, never saved: it ends with death,
 * logout and server stop, goes on through dimension changes and is copied when leaving the End (new player object).
 */
public final class AffixWindow {
    final ResourceKey<AffixDefinition> suffix;
    /** The affix as it was at the sip that set the window (running windows keep it, concept 9.5). */
    AffixDefinition definition;
    /** The value of the suffix (percent as in the file); NaN for a type without a value. */
    double value;
    /** Game time at which the window ends. */
    long endTick;
    /** Full length of the window that decides the end, in ticks (for the display). */
    int totalTicks;
    /** Slot of the sip that decides the end (0 = slot 1), for the display at the slot. */
    int slot;

    AffixWindow(ResourceKey<AffixDefinition> suffix, AffixDefinition definition, double value, long endTick, int totalTicks,
                int slot) {
        this.suffix = suffix;
        this.definition = definition;
        this.value = value;
        this.endTick = endTick;
        this.totalTicks = totalTicks;
        this.slot = slot;
    }

    AffixWindow copy() {
        return new AffixWindow(suffix, definition, value, endTick, totalTicks, slot);
    }

    public ResourceKey<AffixDefinition> suffix() {
        return suffix;
    }

    public AffixDefinition definition() {
        return definition;
    }

    public double value() {
        return value;
    }

    public long endTick() {
        return endTick;
    }

    public int totalTicks() {
        return totalTicks;
    }

    public int slot() {
        return slot;
    }

    /** Ticks left at this game time, never below 0. */
    public long remaining(long gameTime) {
        return Math.max(0, endTick - gameTime);
    }

    @Override
    public String toString() {
        return suffix.location() + " value " + value + " slot " + (slot + 1) + " end " + endTick + " (" + totalTicks + "t)";
    }
}
