package com.drehverschluss.flaskborne.loot;

import com.drehverschluss.flaskborne.Constants;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * {@code roll_min} and {@code roll_max} of 0.2.0 (the lowest and highest roll of a found template) in rule files and loot
 * tables: still read, without any effect since affix and value are drawn after smithing (concept 10). Counted while the data
 * loads, so the log gets one line per load and not one per entry.
 */
public final class LegacyRolls {
    private static final AtomicInteger SEEN = new AtomicInteger();

    private LegacyRolls() {}

    /** A rule or loot function with one of the two old keys was read. */
    static void seen() {
        SEEN.incrementAndGet();
    }

    /** After all data is loaded: one INFO line if there was any, then the count starts again. */
    public static void report() {
        int count = SEEN.getAndSet(0);
        if (count > 0) {
            Constants.LOG.info("roll_min and roll_max of flask templates have no effect any more and can be removed ({} rule(s) or "
                    + "loot function(s) of data packs still have them): affix and value are rolled after smithing", count);
        }
    }
}
