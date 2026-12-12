package com.drehverschluss.flaskborne.drink;

/**
 * What became of a sip, sent back to the drinking player ({@code flaskborne:drink_result}). Every result except
 * {@link #DRUNK} plays the "empty" sound on the client. In phase 5 this is what the API listener gets.
 */
public enum DrinkResult {
    /** Charges taken, effect started. */
    DRUNK,
    /** Nothing in the slot (or the slot does not exist for this player). */
    EMPTY_SLOT,
    /** Fewer charges than one sip costs. */
    NOT_ENOUGH_CHARGES,
    /** Something that is not a flask, or a flask with a missing or invalid definition. Nothing changes. */
    INVALID_FLASK;

    private static final DrinkResult[] VALUES = values();

    /** For the network: unknown ordinals become {@link #INVALID_FLASK}. */
    public static DrinkResult byId(int id) {
        return id >= 0 && id < VALUES.length ? VALUES[id] : INVALID_FLASK;
    }
}
