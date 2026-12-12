package com.drehverschluss.flaskborne.config;

/** How the HUD shows the remaining time of a running effect over time ({@code hud.durationStyle}). */
public enum DurationStyle {
    /** Horizontal bar 16 x 2 over the two lowest rows of the item, runs down from right to left. */
    BAR,
    /** Remaining time below the slot ("0:05"). */
    TEXT,
    /** Nothing. */
    NONE
}
