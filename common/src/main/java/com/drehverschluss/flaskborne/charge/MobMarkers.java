package com.drehverschluss.flaskborne.charge;

import com.drehverschluss.flaskborne.Constants;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

/**
 * Markers for mobs that are bosses or minibosses without a type of their own (concept 9.7, phase 8 report 6.3): an
 * Apotheosis invader is a normal skeleton with a mark in its data, a Brutal Boss a normal zombie with a capability. The
 * loader registers one marker per installed mod (only when that mod is loaded, without a compile dependency); recharging
 * asks them after {@code flaskborne:no_charges} ({@link FlaskCharging}), the mob drop rules ask them for the marker ids
 * ({@code markers} in {@code mob_drops}, concept 9.6).
 * <p>
 * Every mark has an id (the one the mob drop rules use, e.g. {@code apotheosis:invader}) and a kind for the charges
 * (boss or miniboss). A marker that throws is logged once and asked no more.
 */
public final class MobMarkers {
    /** What a marker says about a mob for the charges. */
    public enum Kind {
        BOSS,
        MINIBOSS
    }

    /** One mark: its id for the mob drop rules and its kind for the charges. */
    public record Mark(ResourceLocation id, Kind kind) {}

    /** Apotheosis invader ({@code apoth.boss}): a boss. */
    public static final Mark APOTHEOSIS_INVADER = new Mark(ResourceLocation.fromNamespaceAndPath("apotheosis", "invader"), Kind.BOSS);
    /** Apotheosis elite ({@code apoth.miniboss}): a miniboss. */
    public static final Mark APOTHEOSIS_ELITE = new Mark(ResourceLocation.fromNamespaceAndPath("apotheosis", "elite"), Kind.MINIBOSS);
    /** A Brutal Boss: a boss. */
    public static final Mark BRUTAL_BOSS = new Mark(ResourceLocation.fromNamespaceAndPath("brutalbosses", "boss"), Kind.BOSS);

    /** The marker ids Flaskborne knows (whether or not their mod is installed); a rule with another id gets a WARN line. */
    public static final Set<ResourceLocation> KNOWN_IDS = Set.of(APOTHEOSIS_INVADER.id(), APOTHEOSIS_ELITE.id(), BRUTAL_BOSS.id());

    /**
     * One marker: the marks of a mob, an empty list if this marker does not know it (never null). Must be cheap (asked on
     * every death and boss hit).
     */
    @FunctionalInterface
    public interface Marker {
        List<Mark> of(LivingEntity entity);
    }

    private record Named(String mod, Marker marker) {}

    private static final List<Named> MARKERS = new CopyOnWriteArrayList<>();
    private static final Set<String> FAILED = ConcurrentHashMap.newKeySet();

    private MobMarkers() {}

    /** Called by the loader for an installed mod ({@code mod}: the mod id, for log lines). */
    public static void register(String mod, Marker marker) {
        MARKERS.add(new Named(mod, marker));
        Constants.LOG.info("Flaskborne: boss marker for {} active", mod);
    }

    /** Mod ids of the registered markers. */
    public static List<String> mods() {
        return MARKERS.stream().map(Named::mod).toList();
    }

    /** Is any marker registered (one of the mods installed)? */
    public static boolean any() {
        return !MARKERS.isEmpty();
    }

    /** All marks of this mob by all markers; an empty list for most mobs. */
    public static List<Mark> marks(LivingEntity entity) {
        List<Mark> found = List.of();
        for (Named named : MARKERS) {
            if (FAILED.contains(named.mod())) {
                continue;
            }
            List<Mark> marks;
            try {
                marks = named.marker().of(entity);
            } catch (RuntimeException | LinkageError e) {
                FAILED.add(named.mod());
                Constants.LOG.warn("Flaskborne: boss marker for {} failed and is off from now on", named.mod(), e);
                continue;
            }
            if (marks.isEmpty()) {
                continue;
            }
            if (found.isEmpty()) {
                found = marks;
            } else {
                List<Mark> both = new ArrayList<>(found);
                both.addAll(marks);
                found = both;
            }
        }
        return found;
    }

    /** The kind of this mob by any marker (boss wins over miniboss); null if no marker knows it. */
    @Nullable
    public static Kind of(LivingEntity entity) {
        Kind found = null;
        for (Mark mark : marks(entity)) {
            if (mark.kind() == Kind.BOSS) {
                return Kind.BOSS;
            }
            found = mark.kind();
        }
        return found;
    }
}
