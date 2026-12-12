package com.drehverschluss.flaskborne.config;

/** How the HUD shows the charges of a flask ({@code hud.chargeStyle}). */
public enum ChargeStyle {
    /** The upper part of the item (the missing share) is greyed and darker. */
    FILL,
    /** Number of sips the charges are enough for, bottom right like an item count. */
    COUNT,
    /** Vertical bar over the two right columns of the item, with a mark at "enough for one sip". */
    BAR,
    /** Nothing (a flask that cannot be drunk is still greyed). */
    NONE
}
