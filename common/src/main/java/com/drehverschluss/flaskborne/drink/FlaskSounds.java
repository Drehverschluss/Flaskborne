package com.drehverschluss.flaskborne.drink;

import com.drehverschluss.flaskborne.Constants;
import net.minecraft.sounds.SoundEvent;

/**
 * The sound events of Flaskborne (created here, registered by the loader). Until own sounds exist, sounds.json points
 * them to vanilla sounds.
 */
public final class FlaskSounds {
    /** A sip: played on the server at the player, everyone around hears it. */
    public static final SoundEvent DRINK = SoundEvent.createVariableRangeEvent(Constants.id("flask.drink"));
    /** Empty slot, not enough charges, unknown flask: only the drinking player hears it. */
    public static final SoundEvent EMPTY = SoundEvent.createVariableRangeEvent(Constants.id("flask.empty"));

    private FlaskSounds() {}
}
