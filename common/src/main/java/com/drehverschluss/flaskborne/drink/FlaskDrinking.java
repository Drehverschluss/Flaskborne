package com.drehverschluss.flaskborne.drink;

import com.drehverschluss.flaskborne.Constants;
import com.drehverschluss.flaskborne.config.FlaskborneServerConfig;
import com.drehverschluss.flaskborne.flask.EquippedFlasks;
import com.drehverschluss.flaskborne.flask.FlaskDefinition;
import com.drehverschluss.flaskborne.flask.FlaskEffect;
import com.drehverschluss.flaskborne.flask.FlaskEffects;
import com.drehverschluss.flaskborne.flask.FlaskStats;
import com.drehverschluss.flaskborne.flask.Flasks;
import com.drehverschluss.flaskborne.platform.Services;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * A sip from a flask slot (server side, concept 3.2): check the slot, take the charges, give the instant share at once
 * and the rest over the duration, sound and particles. Every number comes from {@link FlaskStats} (quality and prefixes,
 * concept 9.3), read at the moment of the sip. Drinking at full life or mana is allowed (concept 3.2): the
 * charges are used and the effect runs anyway. With {@code flasks.onePerEffect} on, a flask whose effect a lower slot
 * already has counts as invalid ({@link EquippedFlasks#blockedByLowerSlot}). A suffix that works opens or extends its
 * effect window ({@link AffixWindows#onSip}).
 */
public final class FlaskDrinking {
    private FlaskDrinking() {}

    /**
     * Drinks from {@code slot} (0 = slot 1). Returns the result for the client, or null when the request is dropped
     * without an answer (dead or spectating player, a slot index the player does not have).
     */
    @Nullable
    public static DrinkResult drink(ServerPlayer player, int slot, FlaskRecoveries recoveries) {
        String name = player.getGameProfile().getName();
        if (!player.isAlive() || player.isSpectator()) {
            Constants.LOG.debug("Drink request of {} for slot {} dropped: dead or spectator", name, slot + 1);
            return null;
        }
        int count = Services.SLOTS.count(player);
        if (slot < 0 || slot >= count) {
            Constants.LOG.debug("Drink request of {} for slot index {} dropped: {} flask slot(s)", name, slot, count);
            return null;
        }
        ItemStack stack = Services.SLOTS.get(player, slot);
        if (stack.isEmpty()) {
            return DrinkResult.EMPTY_SLOT;
        }
        FlaskStats stats = Flasks.isFlask(stack) ? FlaskStats.of(player.registryAccess(), stack) : null;
        FlaskDefinition def = stats == null ? null : stats.definition();
        FlaskEffect effect = def == null ? null : FlaskEffects.get(def.effect());
        if (def == null || effect == null || !effect.available() || EquippedFlasks.blockedByLowerSlot(player, slot, def)) {
            return DrinkResult.INVALID_FLASK;
        }
        int charges = Flasks.charges(stack, stats);
        if (charges < stats.chargesPerUse()) {
            return DrinkResult.NOT_ENOUGH_CHARGES;
        }
        // P8 looks at life before anything of this sip is given
        boolean lowLife = stats.lowLifeInstant(player);
        // charges on the stack in the slot itself (stack.set), the slot mod syncs it
        Flasks.setCharges(player.registryAccess(), stack, charges - stats.chargesPerUse());

        // the maximum and the affixes at the moment of the sip; the amount stays fixed after that (concept 9.5)
        double maximum = Flasks.maximum(def, player);
        double amount = stats.amount(maximum);
        double instant;
        if (lowLife) {
            // P8: the whole sip at once, with less amount
            amount *= stats.lowLifeFactor();
            instant = amount;
        } else {
            instant = stats.durationTicks() <= 0 ? amount : amount * stats.instantShare();
        }
        double overTime = amount - instant;
        Constants.LOG.debug("{} drinks slot {}: {} {} ({} + {} x max {}, factor {}, instant {}, {} ticks{})", name, slot + 1,
                amount, effect.id(), def.amount(), def.amountPercent(), maximum, stats.amountFactor(), instant,
                stats.durationTicks(), lowLife ? ", low life" : "");
        effect.apply(player, instant);
        if (overTime > 0 && stats.durationTicks() > 0) {
            ResourceKey<FlaskDefinition> key = Flasks.key(stack);
            recoveries.add(player, effect, overTime, stats.durationTicks(), slot, key);
            RecoveryDisplay.onSip(player, recoveries, effect);
        }
        // suffix: open or extend its effect window (concept 9.4)
        AffixWindows.onSip(player, recoveries, stats, slot, lowLife || stats.instant());
        playEffects(player, effect);
        return DrinkResult.DRUNK;
    }

    /** Drink sound for everyone around (PLAYERS) and a few particles in the effect's color. */
    static void playEffects(ServerPlayer player, FlaskEffect effect) {
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), FlaskSounds.DRINK, SoundSource.PLAYERS,
                1.0F, 0.9F + player.getRandom().nextFloat() * 0.2F);
        int particles = FlaskborneServerConfig.particles();
        if (particles > 0 && player.level() instanceof ServerLevel level) {
            level.sendParticles(ColorParticleOption.create(ParticleTypes.ENTITY_EFFECT, effect.color()),
                    player.getX(), player.getY() + player.getBbHeight() * 0.6, player.getZ(),
                    particles, 0.3, 0.35, 0.3, 0.0);
        }
    }
}
