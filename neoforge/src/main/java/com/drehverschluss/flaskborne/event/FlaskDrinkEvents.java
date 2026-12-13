package com.drehverschluss.flaskborne.event;

import com.drehverschluss.flaskborne.Constants;
import com.drehverschluss.flaskborne.drink.AffixWindows;
import com.drehverschluss.flaskborne.drink.FlaskRecoveries;
import com.drehverschluss.flaskborne.drink.RecoveryDisplay;
import com.drehverschluss.flaskborne.drink.SlotTiming;
import com.drehverschluss.flaskborne.platform.Services;
import com.drehverschluss.flaskborne.registry.FlaskborneRegistries;
import java.util.Map;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * The running effects over time and the effect windows of the suffixes (data attachment {@code flaskborne:recoveries},
 * server only):
 * <ul>
 *   <li>tick in {@code PlayerTickEvent.Post} on the server (also ends windows and puts out fire, {@link AffixWindows});</li>
 *   <li>death: everything ends (the attachment has no copyOnDeath, so nothing heals after the respawn), the attribute
 *       modifiers of the windows are taken off;</li>
 *   <li>logout: nothing is saved (no serializer);</li>
 *   <li>display effect ({@link RecoveryDisplay}): set by a sip, shortened or removed with the timings, removed on login;</li>
 *   <li>dimension change: same player object in NeoForge 21.1 ({@code ServerPlayer.changeDimension}), the effects go
 *       on. Only leaving the End through the exit portal makes a new player object ({@code PlayerList.respawn}, clone
 *       without death): NeoForge copies only attachments with a serializer, so the list is copied here, and the attribute
 *       modifiers of the windows (transient, not copied by vanilla) are set again on the new player.</li>
 * </ul>
 * The listeners catch their own errors: a problem with one player never breaks the tick or death of others.
 */
public final class FlaskDrinkEvents {
    private FlaskDrinkEvents() {}

    public static void register() {
        FlaskRecoveries.setAccess(player -> player.getData(FlaskborneRegistries.RECOVERIES));
        NeoForge.EVENT_BUS.addListener(PlayerTickEvent.Post.class, e -> {
            if (e.getEntity() instanceof ServerPlayer player && player.hasData(FlaskborneRegistries.RECOVERIES)) {
                try {
                    tick(player, player.getData(FlaskborneRegistries.RECOVERIES));
                } catch (RuntimeException ex) {
                    Constants.LOG.error("Flaskborne: tick of the running flask effects of {} failed",
                            player.getGameProfile().getName(), ex);
                }
            }
        });
        // lowest and not when cancelled: a mod that saves the player from death keeps the effects running
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, false, LivingDeathEvent.class, e -> {
            if (e.getEntity() instanceof ServerPlayer player && player.hasData(FlaskborneRegistries.RECOVERIES)) {
                try {
                    FlaskRecoveries recoveries = player.getData(FlaskborneRegistries.RECOVERIES);
                    AffixWindows.clear(player, recoveries);
                    recoveries.clear();
                    sendTimingsIfChanged(player, recoveries);
                } catch (RuntimeException ex) {
                    Constants.LOG.error("Flaskborne: ending the flask effects of {} on death failed",
                            player.getGameProfile().getName(), ex);
                }
            }
        });
        NeoForge.EVENT_BUS.addListener(PlayerEvent.Clone.class, e -> {
            if (!e.isWasDeath() && e.getEntity() instanceof ServerPlayer player
                    && e.getOriginal().hasData(FlaskborneRegistries.RECOVERIES)) {
                try {
                    FlaskRecoveries recoveries = player.getData(FlaskborneRegistries.RECOVERIES);
                    recoveries.copyFrom(e.getOriginal().getData(FlaskborneRegistries.RECOVERIES));
                    AffixWindows.reapply(player, recoveries);
                } catch (RuntimeException ex) {
                    Constants.LOG.error("Flaskborne: copying the flask effects of {} failed",
                            player.getGameProfile().getName(), ex);
                }
            }
        });
    }

    static void tick(ServerPlayer player, FlaskRecoveries recoveries) {
        if (recoveries.isEmpty()) {
            return;
        }
        if (player.isDeadOrDying()) {
            AffixWindows.clear(player, recoveries);
            recoveries.clear();
            sendTimingsIfChanged(player, recoveries);
            return;
        }
        boolean ended = recoveries.tick(player);
        ended |= AffixWindows.tick(player, recoveries);
        if (ended) {
            sendTimingsIfChanged(player, recoveries);
        }
    }

    /**
     * Sends the timings per slot if they changed since the last time (start or end of an effect), and shortens or removes
     * the display effects whose sips ended.
     */
    public static void sendTimingsIfChanged(ServerPlayer player, FlaskRecoveries recoveries) {
        Map<Integer, SlotTiming> changed = recoveries.changedTimings();
        if (changed != null) {
            Services.NETWORK.sendTimings(player, changed.values());
            RecoveryDisplay.afterChange(player, recoveries);
        }
    }
}
