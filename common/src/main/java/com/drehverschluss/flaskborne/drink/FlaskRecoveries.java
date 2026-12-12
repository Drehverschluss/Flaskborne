package com.drehverschluss.flaskborne.drink;

import com.drehverschluss.flaskborne.Constants;
import com.drehverschluss.flaskborne.config.FlaskborneServerConfig;
import com.drehverschluss.flaskborne.flask.FlaskDefinition;
import com.drehverschluss.flaskborne.flask.FlaskEffect;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;

/**
 * The running effects over time of one player (server side), kept as a data attachment by the loader: one entry per
 * sip. No MobEffect (it cannot stack and milk would remove it, concept 3.2). Not saved: on logout everything is gone,
 * on death the loader clears the list (the attachment is not copied to the respawned player).
 */
public final class FlaskRecoveries {
    // Step length (recovery.stepTicks: every call of the mana API is one event + one packet, concept 3.2) and the most
    // running entries per player (recovery.maxEntries, a guard) come from the server config.

    /** Step amounts are multiples of 1/STEP_GRID (exact in float, health is a float). */
    static final double STEP_GRID = 64;

    private static Function<ServerPlayer, FlaskRecoveries> access = player -> null;

    private final List<ActiveRecovery> entries = new ArrayList<>();
    /** What the client was last told (slot -> timing), to send only changes. */
    private Map<Integer, SlotTiming> sentTimings = Map.of();

    /** Set by the loader: how to get the list of a player (the data attachment). */
    public static void setAccess(Function<ServerPlayer, FlaskRecoveries> getter) {
        access = getter;
    }

    /** The running effects of a player (server side). */
    public static FlaskRecoveries of(ServerPlayer player) {
        FlaskRecoveries recoveries = access.apply(player);
        return recoveries != null ? recoveries : new FlaskRecoveries();
    }

    public List<ActiveRecovery> entries() {
        return Collections.unmodifiableList(entries);
    }

    public boolean isEmpty() {
        return entries.isEmpty();
    }

    /** Adds a sip over time. Beyond {@code recovery.maxEntries} the oldest entry gives its rest at once and ends. */
    public ActiveRecovery add(ServerPlayer player, FlaskEffect effect, double amount, int ticks, int slot,
                              ResourceKey<FlaskDefinition> definition) {
        int maxEntries = FlaskborneServerConfig.maxEntries();
        while (!entries.isEmpty() && entries.size() >= maxEntries) {
            ActiveRecovery oldest = entries.remove(0);
            Constants.LOG.debug("Too many running flask effects for {}, finishing the oldest at once: {}",
                    player.getGameProfile().getName(), oldest);
            give(player, oldest, oldest.totalAmount - oldest.given);
        }
        ActiveRecovery entry = new ActiveRecovery(effect, amount, ticks, slot, definition, player.level().getGameTime());
        entries.add(entry);
        return entry;
    }

    /**
     * One server tick: every {@code recovery.stepTicks} ticks each entry gets its share so far; the last step gets exactly the rest,
     * so the sum is always the full amount. Returns true if an entry ended (the client timings changed).
     */
    public boolean tick(ServerPlayer player) {
        boolean ended = false;
        int stepTicks = FlaskborneServerConfig.stepTicks();
        for (int i = 0; i < entries.size(); i++) {
            ActiveRecovery entry = entries.get(i);
            entry.elapsed++;
            boolean last = entry.elapsed >= entry.totalTicks;
            if (!last && entry.elapsed % stepTicks != 0) {
                continue;
            }
            // steps on a 1/64 grid: exact in float, so health adds up without residue (8 in 12 steps gives 12.000001
            // otherwise, and the HUD rounds that up to 13); the last step gets exactly the rest
            double target = last ? entry.totalAmount
                    : Math.floor(entry.totalAmount * entry.elapsed / entry.totalTicks * STEP_GRID) / STEP_GRID;
            double step = target - entry.given;
            entry.given = target;
            give(player, entry, step);
            if (last) {
                entries.remove(i--);
                ended = true;
            }
        }
        return ended;
    }

    /** Ends everything without giving the rest (death). */
    public void clear() {
        entries.clear();
    }

    /** Takes over the running entries of the old player object (respawn without death, e.g. leaving the End). */
    public void copyFrom(FlaskRecoveries other) {
        entries.clear();
        entries.addAll(other.entries);
        sentTimings = other.sentTimings;
    }

    /** Per slot: end and duration of the sip that ends last. */
    public Map<Integer, SlotTiming> timings() {
        Map<Integer, SlotTiming> out = new HashMap<>();
        for (ActiveRecovery entry : entries) {
            SlotTiming current = out.get(entry.slot);
            if (current == null || entry.endTick > current.endTick()) {
                out.put(entry.slot, new SlotTiming(entry.slot, entry.endTick, entry.totalTicks));
            }
        }
        return out;
    }

    /** The timings if they differ from what the client was last told (and remembers them as sent); null = no change. */
    public Map<Integer, SlotTiming> changedTimings() {
        Map<Integer, SlotTiming> now = timings();
        if (now.equals(sentTimings)) {
            return null;
        }
        sentTimings = now;
        return now;
    }

    private static void give(ServerPlayer player, ActiveRecovery entry, double amount) {
        if (amount > 0) {
            entry.effect.apply(player, amount);
        }
    }
}
