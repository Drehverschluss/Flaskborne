package com.drehverschluss.flaskborne.drink;

import com.drehverschluss.flaskborne.Constants;
import com.drehverschluss.flaskborne.affix.AffixDefinition;
import com.drehverschluss.flaskborne.affix.AffixSlot;
import com.drehverschluss.flaskborne.affix.AffixType;
import com.drehverschluss.flaskborne.affix.AffixTypes;
import com.drehverschluss.flaskborne.affix.ResolvedAffix;
import com.drehverschluss.flaskborne.config.FlaskborneServerConfig;
import com.drehverschluss.flaskborne.flask.FlaskStats;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import org.jetbrains.annotations.Nullable;

/**
 * What the suffixes do in their effect window (concept 9.4, phase 8 report 5; server only). The windows themselves are kept
 * in {@link FlaskRecoveries}; the loader calls {@link #tick}, {@link #clear}, {@link #reapply}, {@link #blocksEffect} and
 * {@link #damageFactor} from its events. Nothing here knows the mod's own nine suffixes: every affix of the four suffix types
 * works, also those of packs.
 * <ul>
 *   <li>Window: opened by a sip from a flask whose suffix works ({@link FlaskStats#working}). Length: the ticks of the part
 *       over time of this sip ({@link FlaskStats#durationTicks}, shorter with P2); a sip that is instant as a whole (vial, or
 *       P8 made it instant) gets {@code affixes.instantWindowTicks}. A new sip with the same suffix: the later end, the
 *       higher value. A window is open while game time &lt; end.</li>
 *   <li>{@code cleanse}: at the sip every effect of the tag is removed ({@code removeEffect}; a mod that cancels the removal
 *       keeps it). With {@code immune} the loader refuses effects of the tag while the window is open.</li>
 *   <li>{@code extinguish}: fire ticks are cleared every server tick of the player (only when there are some). Damage of
 *       fire blocks and lava stays.</li>
 *   <li>{@code damage_reduction}: damage after armor and enchantments x (1 - value / 100), except the damage types of
 *       {@code exclude}. Different suffixes of this type multiply.</li>
 *   <li>{@code attribute}: a transient modifier {@code flaskborne:affix_window/<namespace>/<path>} (one id per suffix),
 *       amount = value x {@code scale}, operation from the file; replaced when the value changes, removed when the window
 *       ends or the player dies, set again on the new player object after leaving the End. Never permanent: nothing is left
 *       after logout or a server stop.</li>
 * </ul>
 */
public final class AffixWindows {
    /** Path prefix of the attribute modifier ids. */
    public static final String MODIFIER_PATH = "affix_window/";

    private AffixWindows() {}

    /**
     * A sip was taken from a flask: opens or extends the window of its suffix, if it has one that works.
     *
     * @param instantSip the whole sip was instant (vial, flask without duration, or P8 triggered)
     */
    public static void onSip(ServerPlayer player, FlaskRecoveries recoveries, FlaskStats stats, int slot, boolean instantSip) {
        Optional<ResolvedAffix> working = stats.working(AffixSlot.SUFFIX);
        if (working.isEmpty() || working.get().definition() == null) {
            return;
        }
        ResolvedAffix suffix = working.get();
        AffixDefinition def = suffix.definition();
        int length = instantSip || stats.durationTicks() <= 0 ? FlaskborneServerConfig.instantWindowTicks()
                : stats.durationTicks();
        long now = player.level().getGameTime();
        AffixWindow before = recoveries.window(suffix.key());
        AffixDefinition oldDef = before == null ? null : before.definition;
        double oldValue = before == null ? Double.NaN : before.value;

        if (def.type() == AffixTypes.CLEANSE && def.params() instanceof AffixTypes.Cleanse cleanse) {
            removeEffects(player, cleanse);
        }
        AffixWindow window = recoveries.openWindow(suffix.key(), def, suffix.value(), now, length, slot);
        if (def.type() == AffixTypes.EXTINGUISH && player.getRemainingFireTicks() > 0) {
            player.clearFire();
        }
        if (oldDef != null && oldDef != def) {
            // the affix changed between the sips (reload): the old modifier may sit on another attribute
            removeModifier(player, window.suffix, oldDef);
        }
        if (def.type() == AffixTypes.ATTRIBUTE && (oldDef != def || Double.compare(oldValue, window.value) != 0)) {
            applyModifier(player, window);
        }
        Constants.LOG.debug("{} opens the window of {} ({} ticks, slot {}): {}", player.getGameProfile().getName(),
                suffix.key().location(), length, slot + 1, window);
    }

    /**
     * One server tick: ends the windows whose time is up (their modifiers are removed) and puts out fire while an
     * {@code extinguish} window is open. Returns true if a window ended (the client timings changed).
     */
    public static boolean tick(ServerPlayer player, FlaskRecoveries recoveries) {
        if (!recoveries.hasWindows()) {
            return false;
        }
        long now = player.level().getGameTime();
        List<AffixWindow> ended = recoveries.removeEnded(now);
        for (AffixWindow window : ended) {
            removeModifier(player, window.suffix, window.definition);
            Constants.LOG.debug("{}: window of {} ended", player.getGameProfile().getName(), window.suffix.location());
        }
        if (player.getRemainingFireTicks() > 0 && has(recoveries, AffixTypes.EXTINGUISH, now)) {
            player.clearFire();
        }
        return !ended.isEmpty();
    }

    /** Death: every window ends at once, the modifiers are taken off the old player object. */
    public static void clear(ServerPlayer player, FlaskRecoveries recoveries) {
        for (AffixWindow window : recoveries.windows()) {
            removeModifier(player, window.suffix, window.definition);
        }
        recoveries.clearWindows();
    }

    /**
     * Leaving the End made a new player object and the windows were copied to it: transient modifiers are not copied, so
     * they are set again here from the windows still open.
     */
    public static void reapply(ServerPlayer player, FlaskRecoveries recoveries) {
        long now = player.level().getGameTime();
        for (AffixWindow window : recoveries.windows()) {
            if (window.endTick > now && window.definition.type() == AffixTypes.ATTRIBUTE) {
                applyModifier(player, window);
            }
        }
    }

    /** Is this effect refused for the player: an open {@code cleanse} window with {@code immune} whose tag has it. */
    public static boolean blocksEffect(ServerPlayer player, FlaskRecoveries recoveries, Holder<MobEffect> effect) {
        if (!recoveries.hasWindows()) {
            return false;
        }
        long now = player.level().getGameTime();
        for (AffixWindow window : recoveries.windows()) {
            if (window.endTick > now && window.definition.type() == AffixTypes.CLEANSE
                    && window.definition.params() instanceof AffixTypes.Cleanse cleanse && cleanse.immune()
                    && effect.is(cleanse.cleanse())) {
                return true;
            }
        }
        return false;
    }

    /** Factor on damage the player takes now (after armor and enchantments): 1 without an open damage reduction window. */
    public static float damageFactor(ServerPlayer player, FlaskRecoveries recoveries, DamageSource source) {
        if (!recoveries.hasWindows()) {
            return 1f;
        }
        long now = player.level().getGameTime();
        double factor = 1;
        for (AffixWindow window : recoveries.windows()) {
            if (window.endTick > now && window.definition.type() == AffixTypes.DAMAGE_REDUCTION
                    && window.definition.params() instanceof AffixTypes.DamageReduction reduction
                    && !Double.isNaN(window.value) && !source.is(reduction.exclude())) {
                factor *= 1 - Math.max(0, Math.min(100, window.value)) / 100.0;
            }
        }
        return (float) factor;
    }

    /** Id of the attribute modifier of a suffix: {@code flaskborne:affix_window/<namespace>/<path>}. */
    public static ResourceLocation modifierId(ResourceKey<AffixDefinition> suffix) {
        ResourceLocation id = suffix.location();
        return Constants.id(MODIFIER_PATH + id.getNamespace() + "/" + id.getPath());
    }

    private static boolean has(FlaskRecoveries recoveries, AffixType<?> type, long now) {
        for (AffixWindow window : recoveries.windows()) {
            if (window.endTick > now && window.definition.type() == type) {
                return true;
            }
        }
        return false;
    }

    /** Removes every effect of the tag; a removal cancelled by another mod ({@code MobEffectEvent.Remove}) is kept. */
    private static void removeEffects(ServerPlayer player, AffixTypes.Cleanse cleanse) {
        List<Holder<MobEffect>> present = new ArrayList<>(player.getActiveEffectsMap().keySet());
        for (Holder<MobEffect> effect : present) {
            if (effect.is(cleanse.cleanse())) {
                boolean removed = player.removeEffect(effect);
                Constants.LOG.debug("{}: cleanse {} -> {}", player.getGameProfile().getName(), effect.getRegisteredName(),
                        removed ? "removed" : "kept (removal cancelled)");
            }
        }
    }

    private static void applyModifier(ServerPlayer player, AffixWindow window) {
        if (!(window.definition.params() instanceof AffixTypes.AttributeBonus bonus) || Double.isNaN(window.value)) {
            return;
        }
        AttributeInstance instance = player.getAttribute(bonus.attribute());
        if (instance == null) {
            Constants.LOG.debug("{} has no attribute {}, suffix {} does nothing", player.getGameProfile().getName(),
                    bonus.attribute().getRegisteredName(), window.suffix.location());
            return;
        }
        instance.addOrUpdateTransientModifier(new AttributeModifier(modifierId(window.suffix), window.value * bonus.scale(),
                bonus.operation()));
    }

    private static void removeModifier(ServerPlayer player, ResourceKey<AffixDefinition> suffix,
                                       @Nullable AffixDefinition definition) {
        if (definition == null || !(definition.params() instanceof AffixTypes.AttributeBonus bonus)) {
            return;
        }
        AttributeInstance instance = player.getAttribute(bonus.attribute());
        if (instance != null) {
            instance.removeModifier(modifierId(suffix));
        }
    }
}
