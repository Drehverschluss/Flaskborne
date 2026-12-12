package com.drehverschluss.flaskborne.api;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Nullable;

/**
 * One flask slot as a display needs it, everything already calculated (quality included). Flaskborne's own HUD draws
 * from the same values. A snapshot: get a new one every frame or tick.
 *
 * @param slot                  slot index, 0 = slot 1 (-1 for {@link #EMPTY})
 * @param stack                 the stack in the slot itself: read it, never change it (empty for an empty slot)
 * @param valid                 the stack is a flask with a valid definition; false also for an empty slot. An invalid
 *                              flask (definition removed by a data pack) has no charges and cannot be drunk
 * @param definition            id of the flask definition, null if there is none on the stack
 * @param effect                id of the effect kind ({@code flaskborne:life}, {@code flaskborne:mana}), null if not valid
 * @param effectColor           ARGB color of the effect kind (0 if not valid)
 * @param charges               current charges (0 if not valid)
 * @param maxCharges            highest number of charges with quality (0 if not valid)
 * @param chargesPerUse         charges one sip costs (0 if not valid)
 * @param drinkable             a key press would drink now: valid, not blocked, enough charges
 * @param blockedByOnePerEffect the server option "at most one flask per effect" is on and a lower slot holds a flask
 *                              with the same effect, so this one does nothing
 * @param effectActive          an effect over time of this slot is running
 * @param remainingTicks        ticks until the effect of this slot that ends last is over (0 if none)
 * @param totalTicks            full duration of that sip in ticks (0 if none)
 * @param remainingShare        {@code remainingTicks / totalTicks}, 1 = just started, 0 = none
 * @param amount                what one sip would restore now, quality included: the fixed part plus the share of the
 *                              player's current maximum ({@code (amount + amount_percent x maximum) x (1 + quality / 100)}).
 *                              The server fixes the amount at the moment of the sip. Only the fixed part where the maximum
 *                              is not known (mana of another player on a client); 0 if not valid
 * @param amountPercent         share of the maximum one sip restores, quality included, as a fraction (0.3 = 30 %; 0 for a
 *                              flask with a fixed amount only and if not valid)
 */
@ApiStatus.Experimental
public record FlaskView(int slot, ItemStack stack, boolean valid, @Nullable ResourceLocation definition,
                        @Nullable ResourceLocation effect, int effectColor, int charges, int maxCharges, int chargesPerUse,
                        boolean drinkable, boolean blockedByOnePerEffect, boolean effectActive, int remainingTicks,
                        int totalTicks, float remainingShare, double amount, float amountPercent) {
    /** No slot, or a slot without a stack. */
    public static final FlaskView EMPTY = new FlaskView(-1, ItemStack.EMPTY, false, null, null, 0, 0, 0, 0, false, false,
            false, 0, 0, 0f, 0, 0f);

    /** Nothing in the slot (or no such slot). */
    public boolean isEmpty() {
        return stack.isEmpty();
    }

    /** Charges as share of the highest number, 0 to 1 (0 if not valid). */
    public float chargeShare() {
        return maxCharges <= 0 ? 0f : Math.min(1f, charges / (float) maxCharges);
    }

    /** How many sips the charges are enough for (0 if not valid). */
    public int sips() {
        return chargesPerUse <= 0 ? 0 : charges / chargesPerUse;
    }

    /** Enough charges for one sip, whether or not the flask is blocked. */
    public boolean enoughCharges() {
        return valid && charges >= chargesPerUse;
    }
}
