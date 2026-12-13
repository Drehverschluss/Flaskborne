package com.drehverschluss.flaskborne.charge;

import com.drehverschluss.flaskborne.Constants;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

/**
 * Markers for mobs that are bosses or minibosses without a type of their own (concept 9.7, phase 8 report 6.3): an
 * Apotheosis invader is a normal skeleton with a mark in its data, a Brutal Boss a normal zombie with a capability. The
 * loader registers one marker per installed mod (only when that mod is loaded, without a compile dependency); recharging
 * asks them after the tags ({@link FlaskCharging}), and the mob drop rules of phase 13 will ask them too.
 * <p>
 * A marker that throws is logged once and asked no more.
 */
public final class MobMarkers {
    /** What a marker says about a mob. */
    public enum Kind {
        BOSS,
        MINIBOSS
    }

    /** One marker: the kind of a mob, or null if this marker does not know it. Must be cheap (asked on every death and boss hit). */
    @FunctionalInterface
    public interface Marker {
        @Nullable
        Kind of(LivingEntity entity);
    }

    private record Named(String id, Marker marker) {}

    private static final List<Named> MARKERS = new CopyOnWriteArrayList<>();
    private static final Set<String> FAILED = ConcurrentHashMap.newKeySet();

    private MobMarkers() {}

    /** Called by the loader for an installed mod ({@code id}: the mod id, for log lines). */
    public static void register(String id, Marker marker) {
        MARKERS.add(new Named(id, marker));
        Constants.LOG.info("Flaskborne: boss marker for {} active", id);
    }

    /** Ids of the registered markers. */
    public static List<String> ids() {
        return MARKERS.stream().map(Named::id).toList();
    }

    /** The kind of this mob by any marker (boss wins over miniboss); null if no marker knows it. */
    @Nullable
    public static Kind of(LivingEntity entity) {
        Kind found = null;
        for (Named named : MARKERS) {
            if (FAILED.contains(named.id())) {
                continue;
            }
            Kind kind;
            try {
                kind = named.marker().of(entity);
            } catch (RuntimeException | LinkageError e) {
                FAILED.add(named.id());
                Constants.LOG.warn("Flaskborne: boss marker for {} failed and is off from now on", named.id(), e);
                continue;
            }
            if (kind == Kind.BOSS) {
                return Kind.BOSS;
            }
            if (kind != null) {
                found = kind;
            }
        }
        return found;
    }
}
