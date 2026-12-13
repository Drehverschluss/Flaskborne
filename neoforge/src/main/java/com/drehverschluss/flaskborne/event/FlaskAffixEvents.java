package com.drehverschluss.flaskborne.event;

import com.drehverschluss.flaskborne.Constants;
import com.drehverschluss.flaskborne.drink.AffixWindows;
import com.drehverschluss.flaskborne.registry.FlaskborneRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;

/**
 * The suffixes that act on events while their effect window is open (concept 9.4, phase 8 report 5; the logic is in
 * {@link AffixWindows}, the window tick in {@link FlaskDrinkEvents}):
 * <ul>
 *   <li>{@code cleanse} with {@code immune}: {@code MobEffectEvent.Applicable} → do not apply, for the effects of the tag.
 *       Covers {@code addEffect} and {@code forceAddEffect} (commands, potions, mobs, spells).</li>
 *   <li>{@code damage_reduction}: {@code LivingDamageEvent.Pre}, priority NORMAL (after armor, enchantments and the
 *       formulas of other mods, before absorption); a shield block never gets here.</li>
 * </ul>
 * Only players with an open window are touched (one attachment check otherwise). Every listener catches its own errors.
 */
public final class FlaskAffixEvents {
    private FlaskAffixEvents() {}

    public static void register() {
        NeoForge.EVENT_BUS.addListener(MobEffectEvent.Applicable.class, e -> {
            if (e.getEntity() instanceof ServerPlayer player && player.hasData(FlaskborneRegistries.RECOVERIES)) {
                try {
                    if (AffixWindows.blocksEffect(player, player.getData(FlaskborneRegistries.RECOVERIES),
                            e.getEffectInstance().getEffect())) {
                        e.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
                        Constants.LOG.debug("{} is immune to {} (suffix window)", player.getGameProfile().getName(),
                                e.getEffectInstance().getEffect().getRegisteredName());
                    }
                } catch (RuntimeException ex) {
                    Constants.LOG.error("Flaskborne: immunity check for {} failed", player.getGameProfile().getName(), ex);
                }
            }
        });
        NeoForge.EVENT_BUS.addListener(EventPriority.NORMAL, LivingDamageEvent.Pre.class, e -> {
            if (e.getEntity() instanceof ServerPlayer player && player.hasData(FlaskborneRegistries.RECOVERIES)) {
                try {
                    float factor = AffixWindows.damageFactor(player, player.getData(FlaskborneRegistries.RECOVERIES),
                            e.getSource());
                    if (factor != 1f) {
                        e.setNewDamage(e.getNewDamage() * factor);
                    }
                } catch (RuntimeException ex) {
                    Constants.LOG.error("Flaskborne: damage reduction for {} failed", player.getGameProfile().getName(), ex);
                }
            }
        });
    }
}
