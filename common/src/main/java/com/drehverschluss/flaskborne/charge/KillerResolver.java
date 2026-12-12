package com.drehverschluss.flaskborne.charge;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.TraceableEntity;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

/**
 * Which player a kill or a hit belongs to (concept 3.3, phase 1 report 6):
 * <ol>
 *   <li>{@code source.getEntity()}: the attacker. A player counts directly (melee, Spell Engine spells: their damage
 *       source names the caster, also for projectiles and clouds). A companion with an owner counts for its owner:
 *       {@link OwnableEntity} (tamed animals; Spell Engine's {@code SummonedEntity} implements it), and
 *       {@link TraceableEntity} (projectiles, evoker fangs, area clouds, primed TNT) for its owner.</li>
 *   <li>Kills only, when that finds no player: {@code victim.getKillCredit()}, the player who hit the victim within the
 *       last 100 ticks (fire, fall, bleeding after a hit; the same rule as vanilla loot and XP). Damage over time
 *       without such a hit has no player.</li>
 * </ol>
 * Whether the player is alive and not a fake player is checked by the caller.
 */
public final class KillerResolver {
    /** Owner chains longer than this are dropped (a summon of a summon of ...; guards against loops). */
    private static final int MAX_OWNER_DEPTH = 8;

    private KillerResolver() {}

    /** The player a kill belongs to, or null. */
    @Nullable
    public static ServerPlayer killer(LivingEntity victim, DamageSource source) {
        ServerPlayer player = attacker(source);
        if (player != null) {
            return player;
        }
        return resolve(victim.getKillCredit());
    }

    /** The player a hit belongs to (no fallback: damage over time is no hit), or null. */
    @Nullable
    public static ServerPlayer attacker(DamageSource source) {
        ServerPlayer player = resolve(source.getEntity());
        return player != null ? player : resolve(source.getDirectEntity());
    }

    /** A player itself, or the player who owns this entity (also through several owners). */
    @Nullable
    public static ServerPlayer resolve(@Nullable Entity entity) {
        for (int depth = 0; entity != null && depth < MAX_OWNER_DEPTH; depth++) {
            if (entity instanceof Player) {
                return entity instanceof ServerPlayer serverPlayer ? serverPlayer : null;
            }
            Entity owner;
            if (entity instanceof OwnableEntity ownable) {
                owner = ownable.getOwner();
            } else if (entity instanceof TraceableEntity traceable) {
                owner = traceable.getOwner();
            } else {
                return null;
            }
            if (owner == entity) {
                return null;
            }
            entity = owner;
        }
        return null;
    }
}
