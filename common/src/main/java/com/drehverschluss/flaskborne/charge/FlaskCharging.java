package com.drehverschluss.flaskborne.charge;

import com.drehverschluss.flaskborne.Constants;
import com.drehverschluss.flaskborne.config.FlaskborneServerConfig;
import com.drehverschluss.flaskborne.flask.EquippedFlasks;
import com.drehverschluss.flaskborne.flask.Flasks;
import com.drehverschluss.flaskborne.platform.Services;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * Charges for kills and boss hits, charges by themselves (P7), charges from the API and full flasks after a respawn
 * (concept 3.3, 9.3, 9.7; server only). The loader calls {@link #onDeath}, {@link #onDamage}, {@link #onPlayerTick},
 * {@link #onRespawn} and {@link #forget}; everything else is decided here.
 * <ul>
 *   <li>Every working equipped flask of the player ({@link EquippedFlasks#working}) gets the amount, kept at its highest
 *       number. Flasks in the inventory, invalid flasks and other players get nothing. One core for kills, boss hits and the
 *       API: {@link #grant}.</li>
 *   <li>What a kill gives (order of concept 9.7, since phase 11): {@code flaskborne:no_charges} (never) → markers
 *       ({@link MobMarkers}, server option {@code charges.markers}: always the boss or miniboss amount) → data map
 *       {@code flaskborne:kill_charges} (the amount) → boss/miniboss tag → monster/animal.</li>
 *   <li>Normal kills (monsters and animals, also a type of the data map that is no boss or miniboss): at most
 *       {@code charges.maxPerSecondFromKills} per player in any 20 ticks (sliding window; a kill that would go beyond it
 *       gets only the rest). The cap is on the amount of the kill, before P6. Bosses and minibosses are not capped.</li>
 *   <li>Boss hits (tag or boss marker): at most once per {@code charges.bossHitCooldownTicks} per player, over all bosses.</li>
 *   <li>P6 ({@code charge_gain}): after the cap every flask gets {@code floor(m x f)} and, with the chance of the rest,
 *       one more (f = 1 + value / 100, random of the player). Kills and boss hits, not the API.</li>
 *   <li>P7 ({@code charge_regen}): every 20 ticks each working flask with P7 counts its share; a whole charge is written
 *       to the stack (one sync per charge), a full flask counts nothing. The fractions are kept in memory per player and
 *       slot and dropped on logout and when the flask in the slot changes.</li>
 * </ul>
 * Kept in memory only (forgotten on logout and when the server stops).
 */
public final class FlaskCharging {
    /** Length of the window of the kill cap: one second. */
    static final int WINDOW_TICKS = 20;
    /** P7 counts every this many server ticks. */
    static final int REGEN_INTERVAL = 20;
    /** P7 counts in units of 1/100 charge per tick and minute: one charge = 1200 ticks x 100. */
    static final long REGEN_UNITS_PER_CHARGE = 1200L * 100;

    /** Charges given for normal kills in the last WINDOW_TICKS ticks, per player (oldest first). */
    private static final Map<UUID, Deque<Grant>> KILL_WINDOW = new HashMap<>();
    /** Server tick of the last boss hit that gave charges, per player. */
    private static final Map<UUID, Integer> LAST_BOSS_HIT = new HashMap<>();
    /** P7 fractions per player and slot. */
    private static final Map<UUID, Map<Integer, Regen>> REGEN = new HashMap<>();

    private record Grant(int tick, int amount) {}

    /** P7 fraction of one slot; {@code stack} is the flask it belongs to (another stack in the slot starts at 0). */
    private static final class Regen {
        final ItemStack stack;
        long units;

        Regen(ItemStack stack) {
            this.stack = stack;
        }
    }

    /**
     * What a kill gives.
     *
     * @param source      kind of the kill (decides the cap: {@link ChargeSource#KILL} and {@link ChargeSource#ANIMAL_KILL}
     *                    are capped)
     * @param amount      charges before the cap and P6
     * @param fromDataMap the amount comes from the data map {@code flaskborne:kill_charges}
     */
    public record KillCharge(ChargeSource source, int amount, boolean fromDataMap) {}

    private FlaskCharging() {}

    /**
     * What kind of victim this is for the charges; null = gives none (without the data map). Order: {@code
     * flaskborne:no_charges} (never), markers (if {@code charges.markers} is on), boss tag, miniboss tag, monster
     * ({@code Enemy}, category MONSTER or {@code flaskborne:grants_charges}), animal ({@link #isAnimal}). A type in both tags
     * counts as a boss; an animal that is also an enemy (hoglin) counts as a monster.
     */
    @Nullable
    public static ChargeSource classify(LivingEntity victim) {
        if (victim.getType().is(FlaskTags.NO_CHARGES)) {
            return null;
        }
        return kind(victim);
    }

    /** {@link #classify} without the no_charges check. */
    @Nullable
    private static ChargeSource kind(LivingEntity victim) {
        ChargeSource marked = markedKind(victim);
        if (marked != null) {
            return marked;
        }
        EntityType<?> type = victim.getType();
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

    /** The marker kind of a mob, null if none or {@code charges.markers} is off. */
    @Nullable
    static MobMarkers.Kind marker(LivingEntity victim) {
        return FlaskborneServerConfig.markers() ? MobMarkers.of(victim) : null;
    }

    /** Boss or miniboss kill by marker, null without a marker (or with {@code charges.markers} off). */
    @Nullable
    private static ChargeSource markedKind(LivingEntity victim) {
        MobMarkers.Kind marker = marker(victim);
        if (marker == MobMarkers.Kind.BOSS) {
            return ChargeSource.BOSS_KILL;
        }
        return marker == MobMarkers.Kind.MINIBOSS ? ChargeSource.MINIBOSS_KILL : null;
    }

    /**
     * What killing this victim gives (order of concept 9.7), null = nothing. A marked mob (Apotheosis invader or elite,
     * Brutal Boss) always gives the boss or miniboss amount of the server config, also when its type is in the data map
     * (user decision after phase 10). Otherwise a type in the data map gives its amount; it counts as boss or miniboss if
     * a tag says so (no cap), else as a normal kill (capped), also when it would give nothing without the data map (e.g. a
     * villager). A data map value of 0 gives nothing.
     */
    @Nullable
    public static KillCharge killCharge(LivingEntity victim) {
        EntityType<?> type = victim.getType();
        if (type.is(FlaskTags.NO_CHARGES)) {
            return null;
        }
        ChargeSource marked = markedKind(victim);
        if (marked != null) {
            return new KillCharge(marked, marked == ChargeSource.BOSS_KILL ? FlaskborneServerConfig.perBossKill()
                    : FlaskborneServerConfig.perMinibossKill(), false);
        }
        Integer mapped = KillCharges.of(type);
        ChargeSource kind = kind(victim);
        if (mapped != null) {
            return mapped > 0 ? new KillCharge(kind != null ? kind : ChargeSource.KILL, mapped, true) : null;
        }
        if (kind == null) {
            return null;
        }
        int amount = switch (kind) {
            case BOSS_KILL -> FlaskborneServerConfig.perBossKill();
            case MINIBOSS_KILL -> FlaskborneServerConfig.perMinibossKill();
            case ANIMAL_KILL -> FlaskborneServerConfig.perAnimalKill();
            default -> FlaskborneServerConfig.perKill();
        };
        return new KillCharge(kind, amount, false);
    }

    /** Do hits on this mob give charges: a boss by tag or by marker, not in {@code flaskborne:no_charges}. */
    public static boolean isBossForHits(LivingEntity victim) {
        EntityType<?> type = victim.getType();
        if (type.is(FlaskTags.NO_CHARGES)) {
            return false;
        }
        return type.is(FlaskTags.BOSSES) || marker(victim) == MobMarkers.Kind.BOSS;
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
        KillCharge charge = killCharge(victim);
        if (charge == null) {
            return;
        }
        ServerPlayer player = eligible(KillerResolver.killer(victim, source));
        if (player == null) {
            return;
        }
        give(player, charge.amount(), charge.source(), victim);
    }

    /** A living entity took damage (after armor, absorption and damage caps). */
    public static void onDamage(LivingEntity victim, DamageSource source, float newDamage) {
        if (victim.level().isClientSide() || !(newDamage > 0) || !isBossForHits(victim)) {
            return;
        }
        ServerPlayer player = eligible(KillerResolver.attacker(source));
        if (player != null) {
            give(player, FlaskborneServerConfig.perBossHit(), ChargeSource.BOSS_HIT, victim);
        }
    }

    /**
     * Charges from another mod or a pack script ({@code FlaskborneApi.grantCharges}): the same rules as a kill (only
     * equipped working flasks, no fake players unless the config allows them, "one per effect"), the kill cap only if
     * {@code capped}, never P6. Returns the charges given over all flasks.
     */
    public static int grantFromApi(ServerPlayer player, int amount, boolean capped) {
        if (amount <= 0 || eligible(player) == null) {
            return 0;
        }
        return grant(player, amount, ChargeSource.API, capped, null);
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

    /**
     * P7, called every server tick for every player: every {@link #REGEN_INTERVAL} ticks each working flask with
     * {@code charge_regen} counts its share and gets every whole charge. Returns the charges given (for tests).
     */
    public static int onPlayerTick(ServerPlayer player) {
        if (player.server.getTickCount() % REGEN_INTERVAL != 0) {
            return 0;
        }
        UUID id = player.getUUID();
        Map<Integer, Regen> slots = REGEN.get(id);
        if (!player.isAlive() || player.isSpectator()) {
            return 0;
        }
        List<EquippedFlasks.Equipped> flasks = EquippedFlasks.working(player);
        Set<Integer> seen = new HashSet<>();
        int given = 0;
        for (EquippedFlasks.Equipped flask : flasks) {
            double perMinute = flask.stats().regenPerMinute();
            if (!(perMinute > 0)) {
                continue;
            }
            if (slots == null) {
                slots = new HashMap<>();
                REGEN.put(id, slots);
            }
            Regen regen = slots.get(flask.slot());
            if (regen == null || regen.stack != flask.stack()) {
                // first count or another flask in the slot: start from 0
                regen = new Regen(flask.stack());
                slots.put(flask.slot(), regen);
            }
            seen.add(flask.slot());
            int charges = Flasks.charges(flask.stack(), flask.stats());
            if (charges >= flask.stats().maxCharges()) {
                continue;
            }
            regen.units += Math.round(perMinute * 100) * (long) REGEN_INTERVAL;
            if (regen.units >= REGEN_UNITS_PER_CHARGE) {
                long whole = regen.units / REGEN_UNITS_PER_CHARGE;
                regen.units -= whole * REGEN_UNITS_PER_CHARGE;
                int after = Flasks.setCharges(player.registryAccess(), flask.stack(),
                        (int) Math.min(Integer.MAX_VALUE, charges + whole));
                given += Math.max(0, after - charges);
            }
        }
        if (slots != null) {
            slots.keySet().retainAll(seen);
            if (slots.isEmpty()) {
                REGEN.remove(id);
            }
        }
        return given;
    }

    /** Logout: the cap window, the boss cooldown and the P7 fractions of this player are forgotten. */
    public static void forget(UUID player) {
        KILL_WINDOW.remove(player);
        LAST_BOSS_HIT.remove(player);
        REGEN.remove(player);
    }

    /** Server stop: everything forgotten (tick counts start again with the next world). */
    public static void clear() {
        KILL_WINDOW.clear();
        LAST_BOSS_HIT.clear();
        REGEN.clear();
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

    /** A kill or a boss hit: after the cooldown of boss hits, with the cap for normal kills and with P6. */
    static int give(ServerPlayer player, int amount, ChargeSource kind, LivingEntity victim) {
        if (amount <= 0) {
            return 0;
        }
        if (kind == ChargeSource.BOSS_HIT) {
            if (EquippedFlasks.working(player).isEmpty()) {
                return 0;
            }
            UUID id = player.getUUID();
            int tick = player.server.getTickCount();
            Integer last = LAST_BOSS_HIT.get(id);
            if (last != null && tick - last < FlaskborneServerConfig.bossHitCooldownTicks()) {
                return 0;
            }
            LAST_BOSS_HIT.put(id, tick);
        }
        boolean capped = kind == ChargeSource.KILL || kind == ChargeSource.ANIMAL_KILL;
        return grant(player, amount, kind, capped, victim);
    }

    /**
     * The one core of all charges from outside (concept 9.7, phase 8 report 4.7): every working flask of the player gets
     * {@code amount}, after the kill cap if {@code capped} (the cap counts the amount once per player, not per flask) and
     * with P6 for every source but the API. Returns the charges given over all flasks (what the flasks really got, so a
     * full flask counts 0).
     */
    static int grant(ServerPlayer player, int amount, ChargeSource source, boolean capped, @Nullable LivingEntity victim) {
        List<EquippedFlasks.Equipped> flasks = EquippedFlasks.working(player);
        if (flasks.isEmpty() || amount <= 0) {
            return 0;
        }
        if (capped) {
            amount = takeFromKillCap(player.getUUID(), player.server.getTickCount(), amount);
            if (amount <= 0) {
                Constants.LOG.debug("{}: {} gives no charges, cap of {} per second reached", player.getGameProfile().getName(),
                        what(source, victim), FlaskborneServerConfig.maxPerSecondFromKills());
                return 0;
            }
        }
        boolean gain = source != ChargeSource.API;
        RandomSource random = player.getRandom();
        int total = 0;
        for (EquippedFlasks.Equipped flask : flasks) {
            int add = gain ? withGain(amount, flask.stats().chargeGain(), random) : amount;
            int before = Flasks.charges(flask.stack(), flask.stats());
            int after = Flasks.setCharges(player.registryAccess(), flask.stack(),
                    (int) Math.min(Integer.MAX_VALUE, (long) before + add));
            total += Math.max(0, after - before);
        }
        if (Constants.LOG.isDebugEnabled()) {
            Constants.LOG.debug("{}: +{} charges ({}) for {} flask(s), {} given", player.getGameProfile().getName(), amount,
                    what(source, victim), flasks.size(), total);
        }
        return total;
    }

    /** P6: {@code floor(m x f)} plus one more with the chance of the rest. */
    static int withGain(int amount, double factor, RandomSource random) {
        if (factor == 1) {
            return amount;
        }
        double exact = amount * factor;
        int whole = (int) Math.min(Integer.MAX_VALUE, Math.floor(exact));
        double rest = exact - whole;
        return rest > 0 && random.nextDouble() < rest ? whole + 1 : whole;
    }

    private static String what(ChargeSource source, @Nullable LivingEntity victim) {
        return victim == null ? source.toString() : source + " " + BuiltInRegistries.ENTITY_TYPE.getKey(victim.getType());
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
