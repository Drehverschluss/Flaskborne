package com.drehverschluss.flaskborne.affix;

import com.drehverschluss.flaskborne.config.FlaskborneClientConfig;

/**
 * The two colors of the affixes (concept 9.1, phase 10): all prefixes gold, all suffixes turquoise, changeable in the client
 * config ({@code tooltip.prefixColor}, {@code tooltip.suffixColor}). An affix file can set its own {@code color}, which wins.
 * Read every time a line or an icon is drawn, so a change in the settings screen shows at once. On a dedicated server the
 * client config is never read: the defaults count there (only clients draw colors).
 */
public final class AffixColors {
    private AffixColors() {}

    /** RGB color of a slot from the client config. */
    public static int slotColor(AffixSlot slot) {
        return slot == AffixSlot.SUFFIX ? FlaskborneClientConfig.suffixColor() : FlaskborneClientConfig.prefixColor();
    }

    /** RGB color of an affix: its own {@code color}, else the color of the slot. */
    public static int of(AffixDefinition definition, AffixSlot slot) {
        return definition.color().orElseGet(() -> slotColor(slot));
    }
}
