package com.drehverschluss.flaskborne.drink;

/**
 * The running effect over time of one flask slot, as the client needs it for the display (concept 2.3, "Restdauer am
 * Platz"): the game time at which the last running sip of this slot ends, and how long that sip lasts in total.
 *
 * @param slot       slot index (0 = slot 1)
 * @param endTick    game time ({@code level.getGameTime()}) at which the effect ends
 * @param totalTicks full duration of that sip in ticks
 */
public record SlotTiming(int slot, long endTick, int totalTicks) {
    /** Ticks left at this game time, never below 0. */
    public long remaining(long gameTime) {
        return Math.max(0, endTick - gameTime);
    }

    /** Share still to come, 1 = just started, 0 = over. */
    public float remainingShare(long gameTime) {
        return totalTicks <= 0 ? 0 : Math.min(1f, remaining(gameTime) / (float) totalTicks);
    }
}
