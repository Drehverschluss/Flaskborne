package com.drehverschluss.flaskborne.api;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.ApiStatus;

/**
 * One affix of a flask as a display needs it (part of {@link FlaskView}, new in Flaskborne 0.2.0).
 *
 * @param slot   prefix or suffix
 * @param id     id of the affix ({@code flaskborne:generous}); also for an affix a data pack removed
 * @param value  the rolled value as the tooltip shows it (14 for "+14% amount recovered"); NaN for an affix without a
 *               value (cleansing suffixes, "instant below 35 % life") and for an affix that is gone
 * @param text   the effect line as the tooltip shows it ("+14% amount recovered"), or the red line of an affix that does
 *               nothing ("Unknown affix: …", "… does not work on this flask: …")
 * @param color  RGB color of that line: the affix's own color from its file, else the slot color of the client config
 *               (prefixes gold, suffixes turquoise by default); red (0xFF5555) for an affix that does nothing
 * @param active the affix works on this flask (it exists, is valid and fits the flask)
 */
@ApiStatus.Experimental
public record FlaskAffixView(Slot slot, ResourceLocation id, double value, Component text, int color, boolean active) {
    /** The two affix slots of a flask. */
    public enum Slot {
        PREFIX,
        SUFFIX
    }
}
