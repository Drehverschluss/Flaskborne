package com.drehverschluss.flaskborne.platform.services;

import net.minecraft.network.chat.Component;

/**
 * The drink keys, one per flask slot (client only: never call this on a dedicated server). The keys exist from game
 * start, before a datapack tells the number of slots, so there is a fixed number of them (concept 4.4).
 */
public interface IFlaskKeys {
    /** Number of drink keys (slot 1 to N). */
    int count();

    /**
     * Full text of the current binding of a slot's key, as the controls menu shows it ("CTRL + 1", "STRG + 1",
     * "ALT + 1"); empty for a slot without a key. Phase 5 shortens it for the HUD and shows it in full in the tooltip.
     */
    Component keyMessage(int slot);
}
