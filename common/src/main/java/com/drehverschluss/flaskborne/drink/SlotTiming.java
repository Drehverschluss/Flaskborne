package com.drehverschluss.flaskborne.drink;

/**
 * The running effect over time and the effect window of one flask slot, as the client needs them for the display (concept
 * 2.3, "Restdauer am Platz", and 9.8): the game time at which the last running sip of this slot ends and how long that
 * sip lasts in total, and the same for the effect window of a suffix that ends last (phase 11). A part that does not run
 * has end 0 and duration 0.
 *
 * @param slot        slot index (0 = slot 1)
 * @param endTick     game time ({@code level.getGameTime()}) at which the effect over time ends
 * @param totalTicks  full duration of that sip in ticks
 * @param windowEnd   game time at which the effect window ends
 * @param windowTicks full length of that window in ticks
 */
public record SlotTiming(int slot, long endTick, int totalTicks, long windowEnd, int windowTicks) {
    /** Only an effect over time, no window. */
    public SlotTiming(int slot, long endTick, int totalTicks) {
        this(slot, endTick, totalTicks, 0, 0);
    }

    SlotTiming withRecovery(long end, int ticks) {
        return new SlotTiming(slot, end, ticks, windowEnd, windowTicks);
    }

    SlotTiming withWindow(long end, int ticks) {
        return new SlotTiming(slot, endTick, totalTicks, end, ticks);
    }

    /** Ticks left of the effect over time at this game time, never below 0. */
    public long remaining(long gameTime) {
        return Math.max(0, endTick - gameTime);
    }

    /** Share of the effect over time still to come, 1 = just started, 0 = over. */
    public float remainingShare(long gameTime) {
        return totalTicks <= 0 ? 0 : Math.min(1f, remaining(gameTime) / (float) totalTicks);
    }

    /** Ticks left of the effect window at this game time, never below 0. */
    public long windowRemaining(long gameTime) {
        return Math.max(0, windowEnd - gameTime);
    }

    /** Share of the effect window still to come, 1 = just opened, 0 = over. */
    public float windowRemainingShare(long gameTime) {
        return windowTicks <= 0 ? 0 : Math.min(1f, windowRemaining(gameTime) / (float) windowTicks);
    }

    /** Anything of this slot still runs at this game time. */
    public boolean active(long gameTime) {
        return remaining(gameTime) > 0 || windowRemaining(gameTime) > 0;
    }
}
