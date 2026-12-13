package com.drehverschluss.flaskborne.drink;

import com.drehverschluss.flaskborne.Constants;
import com.drehverschluss.flaskborne.affix.AffixDefinition;
import com.drehverschluss.flaskborne.config.FlaskborneServerConfig;
import com.drehverschluss.flaskborne.flask.FlaskDefinition;
import com.drehverschluss.flaskborne.flask.FlaskEffect;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Collection;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

/**
 * The running effects over time of one player (server side), kept as a data attachment by the loader: one entry per
 * sip. No MobEffect (it cannot stack and milk would remove it, concept 3.2). Not saved: on logout everything is gone,
 * on death the loader clears the list (the attachment is not copied to the respawned player). Since phase 11 also the
 * effect windows of the suffixes, one per suffix id ({@link AffixWindow}, what they do: {@link AffixWindows}), with the
 * same life: death, logout and server stop end them, leaving the End copies them.
 */
public final class FlaskRecoveries {
    // Step length (recovery.stepTicks: every call of the mana API is one event + one packet, concept 3.2) and the most
    // running entries per player (recovery.maxEntries, a guard) come from the server config.

    /** Step amounts are multiples of 1/STEP_GRID (exact in float, health is a float). */
    static final double STEP_GRID = 64;

    private static Function<ServerPlayer, FlaskRecoveries> access = player -> null;

    private final List<ActiveRecovery> entries = new ArrayList<>();
    /** Open effect windows per suffix id (concept 9.4). */
    private final Map<ResourceKey<AffixDefinition>, AffixWindow> windows = new LinkedHashMap<>();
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

    /** Nothing runs: no sip over time and no effect window. */
    public boolean isEmpty() {
        return entries.isEmpty() && windows.isEmpty();
    }

    /** No sip over time runs (effect windows not counted). */
    public boolean noRecoveries() {
        return entries.isEmpty();
    }

    // ------------------------------------------------------------------------------------------------ effect windows

    /** The open effect windows (also one whose time is up in this tick and that was not yet removed). */
    public Collection<AffixWindow> windows() {
        return Collections.unmodifiableCollection(windows.values());
    }

    public boolean hasWindows() {
        return !windows.isEmpty();
    }

    /** The window of a suffix, null if none is open. */
    @Nullable
    public AffixWindow window(ResourceKey<AffixDefinition> suffix) {
        return windows.get(suffix);
    }

    /**
     * Opens the window of a suffix for {@code length} ticks from {@code now}, or extends the open one: it ends at the later
     * of both ends (length and slot of the one that ends later), the value is the higher of both (values never add up),
     * the affix the one of the new sip. Returns the window.
     */
    AffixWindow openWindow(ResourceKey<AffixDefinition> suffix, AffixDefinition definition, double value, long now,
                           int length, int slot) {
        long end = now + length;
        AffixWindow window = windows.get(suffix);
        if (window == null) {
            window = new AffixWindow(suffix, definition, value, end, length, slot);
            windows.put(suffix, window);
            return window;
        }
        if (end >= window.endTick) {
            window.endTick = end;
            window.totalTicks = length;
            window.slot = slot;
        }
        window.value = Double.isNaN(window.value) ? value : Double.isNaN(value) ? window.value : Math.max(window.value, value);
        window.definition = definition;
        return window;
    }

    /** Removes and returns the windows whose time is up at this game time. */
    List<AffixWindow> removeEnded(long now) {
        List<AffixWindow> ended = new ArrayList<>(0);
        for (Iterator<AffixWindow> it = windows.values().iterator(); it.hasNext(); ) {
            AffixWindow window = it.next();
            if (window.endTick <= now) {
                it.remove();
                ended.add(window);
            }
        }
        return ended;
    }

    void clearWindows() {
        windows.clear();
    }

    // ------------------------------------------------------------------------------------------------ sips over time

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

    /**
     * Ends the sips over time without giving the rest (death). The windows are ended by {@link AffixWindows#clear}, which
     * also takes their attribute modifiers off.
     */
    public void clear() {
        entries.clear();
    }

    /**
     * Takes over the running entries and windows of the old player object (respawn without death, e.g. leaving the End).
     * The attribute modifiers of the windows are set again by {@link AffixWindows#reapply}.
     */
    public void copyFrom(FlaskRecoveries other) {
        entries.clear();
        entries.addAll(other.entries);
        windows.clear();
        for (AffixWindow window : other.windows.values()) {
            windows.put(window.suffix, window.copy());
        }
        sentTimings = other.sentTimings;
    }

    /**
     * Per slot: end and duration of the sip over time that ends last, and of the effect window that ends last (concept 9.8:
     * the HUD bar shows the later of both).
     */
    public Map<Integer, SlotTiming> timings() {
        Map<Integer, SlotTiming> out = new HashMap<>();
        for (ActiveRecovery entry : entries) {
            SlotTiming current = out.get(entry.slot);
            if (current == null || entry.endTick > current.endTick()) {
                out.put(entry.slot, current == null ? new SlotTiming(entry.slot, entry.endTick, entry.totalTicks)
                        : current.withRecovery(entry.endTick, entry.totalTicks));
            }
        }
        for (AffixWindow window : windows.values()) {
            SlotTiming current = out.get(window.slot);
            if (current == null) {
                out.put(window.slot, new SlotTiming(window.slot, 0, 0, window.endTick, window.totalTicks));
            } else if (window.endTick > current.windowEnd()) {
                out.put(window.slot, current.withWindow(window.endTick, window.totalTicks));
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
