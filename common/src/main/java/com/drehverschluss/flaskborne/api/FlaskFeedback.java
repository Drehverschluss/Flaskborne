package com.drehverschluss.flaskborne.api;

import com.drehverschluss.flaskborne.drink.DrinkResult;
import org.jetbrains.annotations.ApiStatus;

/**
 * What became of a key press on a flask slot, as the local player's client learns it.
 *
 * @param slot   slot index, 0 = slot 1
 * @param result {@link DrinkResult#DRUNK}, or why nothing happened ({@link DrinkResult#EMPTY_SLOT} also for a key of a slot
 *               the player does not have, decided on the client without asking the server)
 */
@ApiStatus.Experimental
public record FlaskFeedback(int slot, DrinkResult result) {}
