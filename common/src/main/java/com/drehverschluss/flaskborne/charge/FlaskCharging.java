package com.drehverschluss.flaskborne.charge;

import com.drehverschluss.flaskborne.Constants;
import com.drehverschluss.flaskborne.config.FlaskborneServerConfig;
import com.drehverschluss.flaskborne.flask.EquippedFlasks;
import com.drehverschluss.flaskborne.flask.Flasks;
import com.drehverschluss.flaskborne.platform.Services;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Enemy;
import org.jetbrains.annotations.Nullable;

/**
 * Charges for kills and boss hits, and full flasks after a respawn (concept 3.3, server only). The loader calls
 * {@link #onDeath}, {@link #onDamage}, {@link #onRespawn} and {@link #forget}; everything else is decided here.
 * <ul>
 *   <li>Every working equipped flask of the player ({@link EquippedFlasks#working}) gets the same amount, kept at its
 *       effective highest number. Flasks in the inventory, invalid flasks and other players get nothing.</li>
 *   <li>Normal kills (monsters and animals): at most {@code charges.maxPerSecondFromKills} per player in any 20 ticks
 *       (sliding window over the last 20 server ticks; a kill that would go beyond it gets only the rest). Bosses and
 *       minibosses are not counted and not capped.</li>
 *   <li>Boss hits: at most once per {@code charges.bossHitCooldownTicks} per player, over all bosses together.</li>
 * </ul>
 * Kept in memory only (forgotten on logout and when the server stops).
 */
public final class FlaskCharging {
    /** Length of the window of the kill cap: one second. */
    static final int WINDOW_TICKS = 20;

    /** Charges given for normal kills in the last WINDOW_TICKS ticks, per player (oldest first). */
    private static final Map<UUID, Deque<Grant>> KILL_WINDOW = new HashMap<>();
    /** Server tick of the last boss hit that gave charges, per player. */
    private static final Map<UUID, Integer> LAST_BOSS_HIT = new HashMap<>();

    private record Grant(int tick, int amount) {}

    private FlaskCharging() {}

    /**
     * What kind of victim this is for the charges; null = gives none. Order (concept 3.3): {@code flaskborne:no_charges}
     * (never) before boss, miniboss, monster ({@code Enemy}, category MONSTER or {@code flaskborne:grants_charges}) and
     * animal ({@link #isAnimal}). An animal that is also an enemy (hoglin) counts as a monster.
     */
    @Nullable
    public static ChargeSource classify(LivingEntity victim) {
        EntityType<?> type = victim.getType();
        if (type.is(FlaskTags.NO_CHARGES)) {
            return null;
        }
        if (type.is(FlaskTags.BOSSES)) {
            return ChargeSource.BOSS_KILL;
        }
        if (type.is(FlaskTags.MINIBOSSES)) {
            return ChargeSource.MINIBOSS_KILL;
        }
        if (victim instanceof Enemy || type.getCategory() == MobCategory.MONSTER || type.is(FlaskTags.GRANTS_CHARGES)) {
            return ChargeSource.KILL;
        }
        if (isAnimal(victim)) {
            return ChargeSource.ANIMAL_KILL;
        }
        return null;
    }

    /**
     * An animal for the charges: a vanilla {@link Animal} (pig, cow, sheep, chicken, horse, fox, bee, goat ...) or a type
     * in {@code flaskborne:animals} (animals of mods that are no {@code Animal}), and no owner (tamed wolves, cats,
     * parrots and horses give nothing). Villagers, fish, squids and bats are no {@code Animal}.
     */
    public static boolean isAnimal(LivingEntity victim) {
        if (!(victim instanceof Animal) && !victim.getType().is(FlaskTags.ANIMALS)) {
            return false;
        }
        return !(victim instanceof OwnableEntity ownable) || ownable.getOwnerUUID() == null;
    }

    /** A living entity died (not cancelled). */
    public static void onDeath(LivingEntity victim, DamageSource source) {
        if (victim.level().isClientSide()) {
            return;
        }
        ChargeSource kind = classify(victim);
        if (kind == null) {
            return;
        }
        ServerPlayer player = eligible(KillerResolver.killer(victim, source));
        if (player == null) {
            return;
        }
        int amount = switch (kind) {
            case BOSS_KILL -> FlaskborneServerConfig.perBossKill();
            case MINIBOSS_KILL -> FlaskborneServerConfig.perMinibossKill();
            case ANIMAL_KILL -> FlaskborneServerConfig.perAnimalKill();
            default -> FlaskborneServerConfig.perKill();
        };
        give(player, amount, kind, victim);
    }

    /** A living entity took damage (after armor, absorption and damage caps). */
    public static void onDamage(LivingEntity victim, DamageSource source, float newDamage) {
        if (victim.level().isClientSide() || !(newDamage > 0)) {
            return;
        }
        EntityType<?> type = victim.getType();
        if (!type.is(FlaskTags.BOSSES) || type.is(FlaskTags.NO_CHARGES)) {
            return;
        }
        ServerPlayer player = eligible(KillerResolver.attacker(source));
        if (player != null) {
            give(player, FlaskborneServerConfig.perBossHit(), ChargeSource.BOSS_HIT, victim);
        }
    }

    /**
     * Respawn: every working flask full, if {@code flasks.refillOnRespawn} is on. Not when leaving the End (no death).
     * Returns the number of flasks filled.
     */
    public static int onRespawn(ServerPlayer player, boolean endConquered) {
        if (endConquered || !FlaskborneServerConfig.refillOnRespawn()) {
            return 0;
        }
        int filled = 0;
        for (EquippedFlasks.Equipped flask : EquippedFlasks.working(player)) {
            if (Flasks.fill(player.registryAccess(), flask.stack()) >= 0) {
                filled++;
            }
        }
        Constants.LOG.debug("Respawn of {}: {} flask(s) filled", player.getGameProfile().getName(), filled);
        return filled;
    }

    /** Logout: the cap window and the boss cooldown of this player are forgotten. */
    public static void forget(UUID player) {
        KILL_WINDOW.remove(player);
        LAST_BOSS_HIT.remove(player);
    }

    /** Server stop: everything forgotten (tick counts start again with the next world). */
    public static void clear() {
        KILL_WINDOW.clear();
        LAST_BOSS_HIT.clear();
    }

    /** The player if alive and real (or fake players are allowed), else null. */
    @Nullable
    static ServerPlayer eligible(@Nullable ServerPlayer player) {
        if (player == null || !player.isAlive() || player.isSpectator()) {
            return null;
        }
        if (!FlaskborneServerConfig.fakePlayers() && Services.PLATFORM.isFakePlayer(player)) {
            return null;
        }
        return player;
    }

    /** Gives the amount to every working flask of the player, after the cap or the cooldown of its kind. */
    static void give(ServerPlayer player, int amount, ChargeSource kind, LivingEntity victim) {
        if (amount <= 0) {
            return;
        }
        List<EquippedFlasks.Equipped> flasks = EquippedFlasks.working(player);
        if (flasks.isEmpty()) {
            return;
        }
        int tick = player.server.getTickCount();
        UUID id = player.getUUID();
        if (kind == ChargeSource.KILL || kind == ChargeSource.ANIMAL_KILL) {
            amount = takeFromKillCap(id, tick, amount);
        } else if (kind == ChargeSource.BOSS_HIT) {
            Integer last = LAST_BOSS_HIT.get(id);
            int cooldown = FlaskborneServerConfig.bossHitCooldownTicks();
            if (last != null && tick - last < cooldown) {
                return;
            }
            LAST_BOSS_HIT.put(id, tick);
        }
        if (amount <= 0) {
            Constants.LOG.debug("{}: kill of {} gives no charges, cap of {} per second reached", player.getGameProfile().getName(),
                    BuiltInRegistries.ENTITY_TYPE.getKey(victim.getType()), FlaskborneServerConfig.maxPerSecondFromKills());
            return;
        }
        int changed = 0;
        for (EquippedFlasks.Equipped flask : flasks) {
            int before = Flasks.charges(flask.stack(), flask.def());
            int after = Flasks.setCharges(player.registryAccess(), flask.stack(), (int) Math.min(Integer.MAX_VALUE, (long) before + amount));
            if (after > before) {
                changed++;
            }
        }
        if (Constants.LOG.isDebugEnabled()) {
            Constants.LOG.debug("{}: +{} charges ({} {}) for {} flask(s), {} changed", player.getGameProfile().getName(), amount,
                    kind, BuiltInRegistries.ENTITY_TYPE.getKey(victim.getType()), flasks.size(), changed);
        }
    }

    /** How much of {@code amount} the kill cap still allows in the last second; books what it allows. */
    static int takeFromKillCap(UUID id, int tick, int amount) {
        int cap = FlaskborneServerConfig.maxPerSecondFromKills();
        if (cap <= 0) {
            return amount;
        }
        Deque<Grant> window = KILL_WINDOW.computeIfAbsent(id, k -> new ArrayDeque<>());
        while (!window.isEmpty() && (tick - window.peekFirst().tick() >= WINDOW_TICKS || tick < window.peekFirst().tick())) {
            window.removeFirst();
        }
        int used = 0;
        for (Grant grant : window) {
            used += grant.amount();
        }
        int allowed = Math.max(0, Math.min(amount, cap - used));
        if (allowed > 0) {
            window.addLast(new Grant(tick, allowed));
        }
        return allowed;
    }
}
