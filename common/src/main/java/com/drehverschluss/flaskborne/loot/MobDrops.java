package com.drehverschluss.flaskborne.loot;

import com.drehverschluss.flaskborne.Constants;
import com.drehverschluss.flaskborne.charge.KillerResolver;
import com.drehverschluss.flaskborne.platform.Services;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;

/**
 * Flasks, shards and affix templates from mobs (concept 9.6), rolled once per death. The loader calls {@link #onDrops}
 * from its drop event (NeoForge: {@code LivingDropsEvent}, which comes exactly once per death, phase 8 report 6.1) and
 * puts the returned item entities into the drops, like vanilla drops (grave mods see them too).
 * <ul>
 *   <li>Only when a player killed the mob, by the rule of {@link KillerResolver} (melee, projectiles, spells, companions,
 *       the kill credit of the last 100 ticks). Never for fake players: the server option {@code charges.fakePlayers} is
 *       about charges and does not count here.</li>
 *   <li>Looting does not matter; the random numbers come from the victim ({@code victim.getRandom()}).</li>
 * </ul>
 */
public final class MobDrops {
    private MobDrops() {}

    /** The item entities this death adds (empty for almost every death). */
    public static List<ItemEntity> onDrops(LivingEntity victim, DamageSource source) {
        if (!(victim.level() instanceof ServerLevel level)) {
            return List.of();
        }
        MobDropRule rule = MobDropRules.select(victim);
        if (rule == null || rule.none() || rule.rolls().isEmpty()) {
            return List.of();
        }
        ServerPlayer killer = KillerResolver.killer(victim, source);
        if (killer == null || Services.PLATFORM.isFakePlayer(killer)) {
            Constants.LOG.debug("Mob drops {}: rule {}, no player killed it", victim.getType(), rule.name());
            return List.of();
        }
        List<ItemEntity> out = new ArrayList<>(3);
        LootRolls.Rolled rolled = rule.rolls().roll(level.registryAccess(), victim.getRandom(), stack -> out.add(drop(victim, stack)));
        if (Constants.LOG.isDebugEnabled()) {
            Constants.LOG.debug("Mob drops {} killed by {}: rule {} -> {}", victim.getType(), killer.getGameProfile().getName(),
                    rule.name(), rolled);
        }
        return out;
    }

    /** An item entity at the mob, the same as vanilla's death drops ({@code spawnAtLocation}: pick-up delay 10 ticks). */
    private static ItemEntity drop(LivingEntity victim, ItemStack stack) {
        ItemEntity item = new ItemEntity(victim.level(), victim.getX(), victim.getY(), victim.getZ(), stack);
        item.setDefaultPickUpDelay();
        return item;
    }
}
