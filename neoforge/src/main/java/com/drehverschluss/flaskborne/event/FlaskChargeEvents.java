package com.drehverschluss.flaskborne.event;

import com.drehverschluss.flaskborne.Constants;
import com.drehverschluss.flaskborne.charge.FlaskCharging;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Events of the charges (server only); the rules are in {@link FlaskCharging} (common):
 * <ul>
 *   <li>{@code LivingDeathEvent}, lowest priority and not when cancelled: a death another mod prevents (totem-like
 *       effects that cancel the event) gives nothing;</li>
 *   <li>{@code LivingDamageEvent.Post}: hits on bosses, after all reductions ({@code getNewDamage()});</li>
 *   <li>{@code PlayerTickEvent.Post}: charges by themselves (P7, every 20 ticks);</li>
 *   <li>{@code PlayerRespawnEvent}: full flasks (in {@code PlayerEvent.Clone} the new slot is still empty, phase 1
 *       report 2.4); not when leaving the End ({@code isEndConquered});</li>
 *   <li>logout and server stop: the cap window, the boss cooldown and the P7 fractions are forgotten.</li>
 * </ul>
 * Every listener catches its own errors, so a problem with one victim never breaks the death or damage of others.
 */
public final class FlaskChargeEvents {
    private FlaskChargeEvents() {}

    public static void register() {
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, false, LivingDeathEvent.class, e -> {
            if (e.getEntity().level().isClientSide()) {
                return;
            }
            try {
                FlaskCharging.onDeath(e.getEntity(), e.getSource());
            } catch (RuntimeException ex) {
                Constants.LOG.error("Flask charges for the death of {} failed", e.getEntity(), ex);
            }
        });
        NeoForge.EVENT_BUS.addListener(LivingDamageEvent.Post.class, e -> {
            if (e.getEntity().level().isClientSide()) {
                return;
            }
            try {
                FlaskCharging.onDamage(e.getEntity(), e.getSource(), e.getNewDamage());
            } catch (RuntimeException ex) {
                Constants.LOG.error("Flask charges for a hit on {} failed", e.getEntity(), ex);
            }
        });
        // P7 (charge_regen): counts every 20 ticks
        NeoForge.EVENT_BUS.addListener(PlayerTickEvent.Post.class, e -> {
            if (e.getEntity() instanceof ServerPlayer player) {
                try {
                    FlaskCharging.onPlayerTick(player);
                } catch (RuntimeException ex) {
                    Constants.LOG.error("Flask charges over time for {} failed", player.getGameProfile().getName(), ex);
                }
            }
        });
        NeoForge.EVENT_BUS.addListener(PlayerEvent.PlayerRespawnEvent.class, e -> {
            if (e.getEntity() instanceof ServerPlayer player) {
                FlaskCharging.onRespawn(player, e.isEndConquered());
            }
        });
        NeoForge.EVENT_BUS.addListener(PlayerEvent.PlayerLoggedOutEvent.class, e -> FlaskCharging.forget(e.getEntity().getUUID()));
        NeoForge.EVENT_BUS.addListener(ServerStoppedEvent.class, e -> FlaskCharging.clear());
    }
}
