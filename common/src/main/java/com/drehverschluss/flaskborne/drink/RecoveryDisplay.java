package com.drehverschluss.flaskborne.drink;

import com.drehverschluss.flaskborne.Constants;
import com.drehverschluss.flaskborne.config.FlaskborneServerConfig;
import com.drehverschluss.flaskborne.flask.FlaskEffect;
import com.drehverschluss.flaskborne.flask.FlaskEffects;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import org.jetbrains.annotations.Nullable;

/**
 * The display effects {@code flaskborne:life_recovery} and {@code flaskborne:mana_recovery} (server side): a status
 * effect without any effect of its own, so HUD mods and the vanilla HUD show a running flask (concept 4.8). Its duration
 * is the rest of the sip of that kind that ends last.
 * <ul>
 *   <li>set (or made longer) only by a new sip: {@code /effect clear} removes it until the next sip, the flask effect
 *       itself goes on;</li>
 *   <li>shortened or removed when sips end; never longer than the real effect;</li>
 *   <li>removed on login (the running effects are not saved, the status effect is) and on death;</li>
 *   <li>leaving the End: vanilla copies the status effects to the new player object ({@code restoreFrom} with
 *       keepEverything), the running effects are copied by the loader, so both go on;</li>
 *   <li>never set with {@code display.mobEffect} false (and removed where it is).</li>
 * </ul>
 * No particles, icon shown. The loader registers the effects under these ids; they have no cures (milk keeps them).
 */
public final class RecoveryDisplay {
    private RecoveryDisplay() {}

    /** Id of the display effect of an effect kind: {@code <namespace>:<path>_recovery}. */
    public static ResourceKey<MobEffect> keyOf(FlaskEffect effect) {
        return ResourceKey.create(Registries.MOB_EFFECT,
                effect.id().withPath(effect.id().getPath() + "_recovery"));
    }

    @Nullable
    private static Holder<MobEffect> holder(FlaskEffect effect) {
        Optional<Holder.Reference<MobEffect>> holder = BuiltInRegistries.MOB_EFFECT.getHolder(keyOf(effect));
        return holder.orElse(null);
    }

    /** End (game time) of the running sip of this kind that ends last, -1 if none runs. */
    private static long lastEnd(FlaskRecoveries recoveries, FlaskEffect effect) {
        long end = -1;
        for (ActiveRecovery entry : recoveries.entries()) {
            if (entry.effect.id().equals(effect.id())) {
                end = Math.max(end, entry.endTick);
            }
        }
        return end;
    }

    /** A sip over time of this kind started: the effect gets the rest of the sip that ends last (set or made longer). */
    public static void onSip(ServerPlayer player, FlaskRecoveries recoveries, FlaskEffect effect) {
        if (!FlaskborneServerConfig.mobEffect()) {
            return;
        }
        Holder<MobEffect> holder = holder(effect);
        long end = lastEnd(recoveries, effect);
        if (holder == null || end < 0) {
            return;
        }
        int duration = (int) Math.min(Integer.MAX_VALUE, end - player.level().getGameTime());
        if (duration <= 0) {
            return;
        }
        MobEffectInstance current = player.getEffect(holder);
        if (current != null && current.getDuration() > duration) {
            // the new sip ends earlier than what is shown: should not happen, the shown one ends last
            player.removeEffect(holder);
        }
        player.addEffect(new MobEffectInstance(holder, duration, 0, false, false, true));
    }

    /**
     * Sips ended (or were all cleared): every display effect that is there gets shortened to the rest of its kind or
     * removed. Never adds one.
     */
    public static void afterChange(ServerPlayer player, FlaskRecoveries recoveries) {
        boolean allowed = FlaskborneServerConfig.mobEffect();
        long now = player.level().getGameTime();
        for (FlaskEffect effect : FlaskEffects.all()) {
            Holder<MobEffect> holder = holder(effect);
            MobEffectInstance current = holder == null ? null : player.getEffect(holder);
            if (current == null) {
                continue;
            }
            long end = lastEnd(recoveries, effect);
            int rest = end < 0 ? 0 : (int) Math.min(Integer.MAX_VALUE, end - now);
            if (!allowed || rest <= 0) {
                player.removeEffect(holder);
            } else if (current.getDuration() > rest) {
                player.removeEffect(holder);
                player.addEffect(new MobEffectInstance(holder, rest, 0, false, false, true));
            }
        }
    }

    /** Login: no effect runs yet, so a saved display effect goes. */
    public static void removeAll(ServerPlayer player) {
        for (FlaskEffect effect : FlaskEffects.all()) {
            Holder<MobEffect> holder = holder(effect);
            if (holder != null && player.removeEffect(holder)) {
                Constants.LOG.debug("Removed the saved display effect {} of {}", holder.getRegisteredName(),
                        player.getGameProfile().getName());
            }
        }
    }
}
