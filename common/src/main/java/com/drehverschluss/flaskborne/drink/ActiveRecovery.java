package com.drehverschluss.flaskborne.drink;

import com.drehverschluss.flaskborne.flask.FlaskDefinition;
import com.drehverschluss.flaskborne.flask.FlaskEffect;
import net.minecraft.resources.ResourceKey;

/**
 * One running sip over time. Every sip runs on its own (stacking, concept 2.2): a second sip adds a second entry.
 * Server only, never saved.
 */
public final class ActiveRecovery {
    /** Effect kind (life, mana, ...). */
    final FlaskEffect effect;
    /** Amount this entry gives over its whole duration (the part over time, quality included). */
    final double totalAmount;
    /** Ticks over which it is given. */
    final int totalTicks;
    /** Slot the sip came from (0 = slot 1), for the display. */
    final int slot;
    /** Definition of the flask, for the display and the API later. */
    final ResourceKey<FlaskDefinition> definition;
    /** Game time at which this entry ends (for the client display). */
    final long endTick;
    /** Amount already given. */
    double given;
    /** Ticks already run. */
    int elapsed;

    ActiveRecovery(FlaskEffect effect, double totalAmount, int totalTicks, int slot,
                   ResourceKey<FlaskDefinition> definition, long startTick) {
        this.effect = effect;
        this.totalAmount = totalAmount;
        this.totalTicks = totalTicks;
        this.slot = slot;
        this.definition = definition;
        this.endTick = startTick + totalTicks;
    }

    public FlaskEffect effect() {
        return effect;
    }

    public double totalAmount() {
        return totalAmount;
    }

    public double given() {
        return given;
    }

    public int remainingTicks() {
        return totalTicks - elapsed;
    }

    public int totalTicks() {
        return totalTicks;
    }

    public int slot() {
        return slot;
    }

    public ResourceKey<FlaskDefinition> definition() {
        return definition;
    }

    @Override
    public String toString() {
        return effect.id() + " slot " + (slot + 1) + " " + given + "/" + totalAmount + " " + elapsed + "/" + totalTicks + "t";
    }
}
