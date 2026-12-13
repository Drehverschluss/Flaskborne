package com.drehverschluss.flaskborne.flask;

import com.drehverschluss.flaskborne.affix.AffixComponents.FlaskAffixes;
import com.drehverschluss.flaskborne.affix.AffixSlot;
import com.drehverschluss.flaskborne.affix.AffixType;
import com.drehverschluss.flaskborne.affix.AffixTypes;
import com.drehverschluss.flaskborne.affix.Affixes;
import com.drehverschluss.flaskborne.affix.ResolvedAffix;
import com.drehverschluss.flaskborne.config.FlaskborneServerConfig;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * Everything a flask stack is, calculated in one place (concept 9.5): definition, quality and the affixes looked up in
 * the registry, and from them every number of the flask. Drinking, recharging, {@link FlaskViews} (API and HUD), the
 * tooltip, commands and JEI read only from here.
 *
 * <p>Prefix rules (concept 9.3, phase 8 report 4): only a prefix that is valid and fits the flask works
 * ({@link #working(AffixSlot)}); one that is gone, invalid or does not fit ({@code applies_to}, e.g. after a pack changed
 * the definition) does nothing. A flask without affixes has exactly the numbers of version 0.1.0.
 * <ul>
 *   <li>P1 {@code amount}: counts together with quality: amount x (1 + (quality + value) / 100)</li>
 *   <li>P2 {@code recovery_rate}: duration = max(stepTicks, round(duration / (1 + value / 100))) in whole ticks</li>
 *   <li>P3 {@code instant_share}: instant share = max(definition, value / 100), amount x (1 - amount_penalty / 100)</li>
 *   <li>P4 {@code max_charges}: before quality: (max_charges + value) x (1 + quality / 100), rounded down</li>
 *   <li>P5 {@code charges_per_use}: max(1, round(charges_per_use x (1 - value / 100)))</li>
 *   <li>P6 {@code charge_gain}: factor 1 + value / 100 on charges from kills and boss hits ({@code FlaskCharging})</li>
 *   <li>P7 {@code charge_regen}: charges per minute while equipped ({@code FlaskCharging})</li>
 *   <li>P8 {@code low_life_instant}: life share below the threshold at the moment of the sip: the whole amount at once,
 *       x (1 - amount_penalty / 100) ({@link #lowLifeInstant})</li>
 * </ul>
 *
 * @param key              the definition key on the stack, null if there is none
 * @param definition       the valid definition, null if it is gone or invalid (then every number is 0)
 * @param quality          quality in percent
 * @param prefix           the prefix looked up (also when it is gone: then {@link ResolvedAffix#known()} is false)
 * @param suffix           the suffix looked up
 * @param maxCharges       highest number of charges (P4 and quality)
 * @param chargesPerUse    charges one sip costs (P5)
 * @param durationTicks    ticks over which the part that is not instant comes (P2); 0 for an instant flask
 * @param instantShare     share of a sip that comes at once, 0 to 1 (P3; 1 for a flask without duration)
 * @param amountFactor     factor on the definition's amount: quality, P1 and the penalty of P3
 * @param lowLifeThreshold P8: life share below which a sip is instant (0.35); NaN without P8
 * @param lowLifeFactor    P8: factor on the amount when it triggers (0.85); 1 without P8
 * @param chargeGain       P6: factor on charges from kills and boss hits; 1 without P6
 * @param regenPerMinute   P7: charges per minute while equipped; 0 without P7
 */
public record FlaskStats(@Nullable ResourceKey<FlaskDefinition> key, @Nullable FlaskDefinition definition, int quality,
                         Optional<ResolvedAffix> prefix, Optional<ResolvedAffix> suffix,
                         int maxCharges, int chargesPerUse, int durationTicks, float instantShare, double amountFactor,
                         double lowLifeThreshold, double lowLifeFactor, double chargeGain, double regenPerMinute) {

    public static FlaskStats of(@Nullable HolderLookup.Provider registries, ItemStack stack) {
        FlaskAffixes affixes = Affixes.of(stack);
        return calculate(Flasks.key(stack), Flasks.validDefinition(registries, stack), Flasks.quality(stack),
                affixes.prefix().map(e -> Affixes.resolve(registries, AffixSlot.PREFIX, e)),
                affixes.suffix().map(e -> Affixes.resolve(registries, AffixSlot.SUFFIX, e)));
    }

    /** All numbers from definition, quality and affixes (the rules in the class comment). */
    static FlaskStats calculate(@Nullable ResourceKey<FlaskDefinition> key, @Nullable FlaskDefinition def, int quality,
                                Optional<ResolvedAffix> prefix, Optional<ResolvedAffix> suffix) {
        if (def == null) {
            return new FlaskStats(key, null, quality, prefix, suffix, 0, 0, 0, 0f, 0, Double.NaN, 1, 1, 0);
        }
        ResolvedAffix working = prefix.filter(a -> a.worksOn(def)).orElse(null);
        AffixType<?> type = working == null ? null : working.definition().type();
        double value = working == null ? Double.NaN : working.value();
        boolean hasValue = !Double.isNaN(value);

        // P4 before quality; without P4 exactly max_charges x (100 + q) / 100 as in 0.1.0
        double extraCharges = type == AffixTypes.MAX_CHARGES && hasValue ? value : 0;
        int maxCharges = (int) Math.max(0, Math.floor((def.maxCharges() + extraCharges) * (100 + quality) / 100.0 + 1e-9));

        int chargesPerUse = def.chargesPerUse();
        if (type == AffixTypes.CHARGES_PER_USE && hasValue) {
            chargesPerUse = (int) Math.max(1, Math.round(chargesPerUse * (1 - value / 100.0)));
        }

        int duration = Math.max(0, def.durationTicks());
        if (type == AffixTypes.RECOVERY_RATE && hasValue && duration > 0) {
            duration = (int) Math.max(FlaskborneServerConfig.stepTicks(), Math.round(duration / (1 + value / 100.0)));
        }

        float instantShare = duration <= 0 ? 1f : def.instantShare();
        double amountFactor = 1 + (quality + (type == AffixTypes.AMOUNT && hasValue ? value : 0)) / 100.0;
        if (type == AffixTypes.INSTANT_SHARE && hasValue) {
            AffixTypes.InstantShare params = (AffixTypes.InstantShare) working.definition().params();
            instantShare = (float) Math.max(instantShare, value / 100.0);
            amountFactor *= 1 - params.amountPenalty() / 100.0;
        }
        amountFactor = Math.max(0, amountFactor);

        double lowLifeThreshold = Double.NaN;
        double lowLifeFactor = 1;
        if (type == AffixTypes.LOW_LIFE_INSTANT) {
            AffixTypes.LowLifeInstant params = (AffixTypes.LowLifeInstant) working.definition().params();
            lowLifeThreshold = params.threshold();
            lowLifeFactor = 1 - params.amountPenalty() / 100.0;
        }
        double chargeGain = type == AffixTypes.CHARGE_GAIN && hasValue ? Math.max(0, 1 + value / 100.0) : 1;
        double regenPerMinute = type == AffixTypes.CHARGE_REGEN && hasValue ? Math.max(0, value) : 0;

        return new FlaskStats(key, def, quality, prefix, suffix, maxCharges, chargesPerUse, duration, instantShare,
                amountFactor, lowLifeThreshold, lowLifeFactor, chargeGain, regenPerMinute);
    }

    public boolean valid() {
        return definition != null;
    }

    /** Prefix, then suffix (those that are on the stack, known or not). */
    public List<ResolvedAffix> affixes() {
        List<ResolvedAffix> out = new ArrayList<>(2);
        prefix.ifPresent(out::add);
        suffix.ifPresent(out::add);
        return out;
    }

    /**
     * The affix of a slot if it works: valid, in the slot of its type and fitting this flask. An affix that is gone, invalid
     * or does not fit does nothing and is left out of the name.
     */
    public Optional<ResolvedAffix> working(AffixSlot slot) {
        Optional<ResolvedAffix> affix = slot == AffixSlot.PREFIX ? prefix : suffix;
        return definition == null ? affix.filter(ResolvedAffix::valid) : affix.filter(a -> a.worksOn(definition));
    }

    /** Is the whole sip instant (a vial, or a flask whose instant share is 1)? */
    public boolean instant() {
        return durationTicks <= 0 || instantShare >= 1;
    }

    /**
     * What one sip restores for this maximum (the definition's fixed part plus its share of the maximum, times
     * {@link #amountFactor}). A maximum that is NaN or not above 0 adds nothing (only the fixed part then). 0 if not valid.
     */
    public double amount(double maximum) {
        if (definition == null) {
            return 0;
        }
        double share = definition.amountPercent() > 0 && maximum > 0 ? definition.amountPercent() * maximum : 0;
        return (definition.amount() + share) * amountFactor;
    }

    /** Share of the maximum one sip restores, all factors included (0.3 = 30 %); 0 if not valid. */
    public double amountPercent() {
        return definition == null ? 0 : definition.amountPercent() * amountFactor;
    }

    /** The maximum the share refers to for this player now ({@link Flasks#maximum}); 0 if not valid. */
    public double maximum(Player player) {
        return definition == null ? 0 : Flasks.maximum(definition, player);
    }

    /** Does the flask have P8 ("instant below a life share")? */
    public boolean hasLowLifeInstant() {
        return !Double.isNaN(lowLifeThreshold);
    }

    /** P8 triggers for this player right now: life / max life below the threshold. */
    public boolean lowLifeInstant(Player player) {
        return hasLowLifeInstant() && player.getMaxHealth() > 0
                && player.getHealth() / player.getMaxHealth() < lowLifeThreshold;
    }
}
