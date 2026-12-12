package com.drehverschluss.flaskborne.charge;

/** Where charges come from: the kind of kill or a hit on a boss. Decides the amount and whether the cap applies. */
public enum ChargeSource {
    /** A normal monster (or something in {@code flaskborne:grants_charges}); capped per second. */
    KILL,
    /** A miniboss ({@code flaskborne:minibosses}), never capped. */
    MINIBOSS_KILL,
    /** A boss ({@code flaskborne:bosses}), never capped. */
    BOSS_KILL,
    /** A damaging hit on a boss, with a cooldown per player. */
    BOSS_HIT
}
