package com.drehverschluss.flaskborne.drink;

import java.util.Collection;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.jetbrains.annotations.Nullable;

/**
 * What the client knows about the running effects over time and the effect windows of its own player: end and duration
 * per slot, as the server sends them when an effect or window starts or ends. Shown at the slot (HUD, API).
 */
public final class ClientFlaskState {
    private static final Map<Integer, SlotTiming> TIMINGS = new ConcurrentHashMap<>();

    private ClientFlaskState() {}

    /** Replaces everything with the server's list (slots not in it have no running effect). */
    public static void setTimings(Collection<SlotTiming> timings) {
        TIMINGS.clear();
        for (SlotTiming timing : timings) {
            TIMINGS.put(timing.slot(), timing);
        }
    }

    /** The running effect and window of a slot; null = none (or both already ended at this game time). */
    @Nullable
    public static SlotTiming timing(int slot, long gameTime) {
        SlotTiming timing = TIMINGS.get(slot);
        return timing == null || !timing.active(gameTime) ? null : timing;
    }

    /** All known timings (also ones that already ran out but were not yet replaced). */
    public static Map<Integer, SlotTiming> all() {
        return Map.copyOf(TIMINGS);
    }

    /** Logout: nothing runs any more. */
    public static void clear() {
        TIMINGS.clear();
    }
}
