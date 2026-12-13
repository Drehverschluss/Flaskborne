package com.drehverschluss.flaskborne.api;

import java.util.List;
import java.util.Optional;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Nullable;

/**
 * One flask slot as a display needs it, everything already calculated (quality and affixes included). Flaskborne's own HUD
 * draws from the same values. A snapshot: get a new one every frame or tick.
 *
 * @param slot                  slot index, 0 = slot 1 (-1 for {@link #EMPTY})
 * @param stack                 the stack in the slot itself: read it, never change it (empty for an empty slot)
 * @param valid                 the stack is a flask with a valid definition; false also for an empty slot. An invalid
 *                              flask (definition removed by a data pack) has no charges and cannot be drunk
 * @param definition            id of the flask definition, null if there is none on the stack
 * @param effect                id of the effect kind ({@code flaskborne:life}, {@code flaskborne:mana}), null if not valid
 * @param effectColor           ARGB color of the effect kind (0 if not valid)
 * @param charges               current charges (0 if not valid)
 * @param maxCharges            highest number of charges with quality and affixes (0 if not valid)
 * @param chargesPerUse         charges one sip costs, affixes included (0 if not valid)
 * @param drinkable             a key press would drink now: valid, not blocked, enough charges
 * @param blockedByOnePerEffect the server option "at most one flask per effect" is on and a lower slot holds a flask
 *                              with the same effect, so this one does nothing
 * @param effectActive          an effect over time of this slot is running (the effect window of a suffix does not count
 *                              here, see {@link #windowActive()} and {@link #timerActive()})
 * @param remainingTicks        ticks until the effect over time of this slot that ends last is over (0 if none)
 * @param totalTicks            full duration of that sip in ticks (0 if none)
 * @param remainingShare        {@code remainingTicks / totalTicks}, 1 = just started, 0 = none
 * @param amount                what one sip would restore now, quality and affixes included: the fixed part plus the share
 *                              of the player's current maximum. The server fixes the amount at the moment of the sip (an
 *                              affix that makes a sip instant below some life does not count here). Only the fixed part where
 *                              the maximum is not known (mana of another player on a client); 0 if not valid
 * @param amountPercent         share of the maximum one sip restores, quality and affixes included, as a fraction (0.3 =
 *                              30 %; 0 for a flask with a fixed amount only and if not valid)
 * @param durationTicks         ticks over which the part of a sip that is not instant comes, affixes included (0 for an
 *                              instant flask and if not valid). New in 0.2.0
 * @param instantShare          share of a sip that comes at once, 0 to 1, affixes included (1 for an instant flask, 0 if not
 *                              valid). New in 0.2.0
 * @param affixes               the affixes on the flask, prefix first (empty without affixes). New in 0.2.0
 * @param windowRemainingTicks  ticks until the effect window of a suffix opened by a sip from this slot is over (0 if none
 *                              is open). A sip opens the window for the duration of its part over time, an instant sip for
 *                              a time the server sets; the suffix acts only while it is open. New in 0.2.0
 * @param windowTotalTicks      full length of that window in ticks (0 if none). New in 0.2.0
 */
@ApiStatus.Experimental
public record FlaskView(int slot, ItemStack stack, boolean valid, @Nullable ResourceLocation definition,
                        @Nullable ResourceLocation effect, int effectColor, int charges, int maxCharges, int chargesPerUse,
                        boolean drinkable, boolean blockedByOnePerEffect, boolean effectActive, int remainingTicks,
                        int totalTicks, float remainingShare, double amount, float amountPercent, int durationTicks,
                        float instantShare, List<FlaskAffixView> affixes, int windowRemainingTicks, int windowTotalTicks) {
    /** No slot, or a slot without a stack. */
    public static final FlaskView EMPTY = new FlaskView(-1, ItemStack.EMPTY, false, null, null, 0, 0, 0, 0, false, false,
            false, 0, 0, 0f, 0, 0f, 0, 0f, List.of(), 0, 0);

    public FlaskView {
        affixes = List.copyOf(affixes);
    }

    /**
     * The constructor of 0.1.0 (kept for code built against it): duration, instant share, affixes and window unknown (0, 0,
     * none, none).
     */
    public FlaskView(int slot, ItemStack stack, boolean valid, @Nullable ResourceLocation definition,
                     @Nullable ResourceLocation effect, int effectColor, int charges, int maxCharges, int chargesPerUse,
                     boolean drinkable, boolean blockedByOnePerEffect, boolean effectActive, int remainingTicks,
                     int totalTicks, float remainingShare, double amount, float amountPercent) {
        this(slot, stack, valid, definition, effect, effectColor, charges, maxCharges, chargesPerUse, drinkable,
                blockedByOnePerEffect, effectActive, remainingTicks, totalTicks, remainingShare, amount, amountPercent, 0, 0f,
                List.of(), 0, 0);
    }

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

    /** An effect window of a suffix opened from this slot is open (new in 0.2.0). */
    public boolean windowActive() {
        return windowRemainingTicks > 0;
    }

    /** {@code windowRemainingTicks / windowTotalTicks}, 1 = just opened, 0 = none (new in 0.2.0). */
    public float windowRemainingShare() {
        return windowTotalTicks <= 0 ? 0f : Math.min(1f, windowRemainingTicks / (float) windowTotalTicks);
    }

    /**
     * Effect over time or effect window of this slot running: what Flaskborne's own HUD shows as remaining time (new in
     * 0.2.0).
     */
    public boolean timerActive() {
        return effectActive || windowActive();
    }

    /** Ticks until the later of effect over time and effect window ends (0 if neither runs; new in 0.2.0). */
    public int timerRemainingTicks() {
        return Math.max(remainingTicks, windowRemainingTicks);
    }

    /**
     * Share still to come of the one that ends later, effect over time or effect window (the bar of Flaskborne's own HUD;
     * 0 if neither runs; new in 0.2.0).
     */
    public float timerRemainingShare() {
        return windowRemainingTicks > remainingTicks ? windowRemainingShare() : remainingShare;
    }

    /** The prefix of the flask, if it has one (new in 0.2.0). */
    public Optional<FlaskAffixView> prefix() {
        return affixes.stream().filter(a -> a.slot() == FlaskAffixView.Slot.PREFIX).findFirst();
    }

    /** The suffix of the flask, if it has one (new in 0.2.0). */
    public Optional<FlaskAffixView> suffix() {
        return affixes.stream().filter(a -> a.slot() == FlaskAffixView.Slot.SUFFIX).findFirst();
    }
}
