package com.drehverschluss.flaskborne.event;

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
 * The running effects over time (data attachment {@code flaskborne:recoveries}, server only):
 * <ul>
 *   <li>tick in {@code PlayerTickEvent.Post} on the server;</li>
 *   <li>death: everything ends (the attachment has no copyOnDeath, so nothing heals after the respawn);</li>
 *   <li>logout: nothing is saved (no serializer);</li>
 *   <li>display effect ({@link RecoveryDisplay}): set by a sip, shortened or removed with the timings, removed on login;</li>
 *   <li>dimension change: same player object in NeoForge 21.1 ({@code ServerPlayer.changeDimension}), the effects go
 *       on. Only leaving the End through the exit portal makes a new player object ({@code PlayerList.respawn}, clone
 *       without death): NeoForge copies only attachments with a serializer, so the list is copied here.</li>
 * </ul>
 */
public final class FlaskDrinkEvents {
    private FlaskDrinkEvents() {}

    public static void register() {
        FlaskRecoveries.setAccess(player -> player.getData(FlaskborneRegistries.RECOVERIES));
        NeoForge.EVENT_BUS.addListener(PlayerTickEvent.Post.class, e -> {
            if (e.getEntity() instanceof ServerPlayer player && player.hasData(FlaskborneRegistries.RECOVERIES)) {
                tick(player, player.getData(FlaskborneRegistries.RECOVERIES));
            }
        });
        // lowest and not when cancelled: a mod that saves the player from death keeps the effects running
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, false, LivingDeathEvent.class, e -> {
            if (e.getEntity() instanceof ServerPlayer player && player.hasData(FlaskborneRegistries.RECOVERIES)) {
                FlaskRecoveries recoveries = player.getData(FlaskborneRegistries.RECOVERIES);
                recoveries.clear();
                sendTimingsIfChanged(player, recoveries);
            }
        });
        NeoForge.EVENT_BUS.addListener(PlayerEvent.Clone.class, e -> {
            if (!e.isWasDeath() && e.getEntity() instanceof ServerPlayer player
                    && e.getOriginal().hasData(FlaskborneRegistries.RECOVERIES)) {
                player.getData(FlaskborneRegistries.RECOVERIES)
                        .copyFrom(e.getOriginal().getData(FlaskborneRegistries.RECOVERIES));
            }
        });
    }

    static void tick(ServerPlayer player, FlaskRecoveries recoveries) {
        if (recoveries.isEmpty()) {
            return;
        }
        if (player.isDeadOrDying()) {
            recoveries.clear();
            sendTimingsIfChanged(player, recoveries);
            return;
        }
        if (recoveries.tick(player)) {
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
