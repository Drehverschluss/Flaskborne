package com.drehverschluss.flaskborne.compat.brutalbosses;

import com.drehverschluss.flaskborne.Constants;
import com.drehverschluss.flaskborne.charge.MobMarkers;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.List;
import net.minecraft.world.entity.LivingEntity;

/**
 * Boss marker for Brutal Bosses (only registered when Brutal Bosses is loaded; no compile dependency, phase 8 report
 * 6.3). Brutal Bosses mixes the interface {@code com.brutalbosses.entity.capability.BossCapEntity} into every {@code Mob};
 * {@code getBossCap()} returns the boss capability (or null) and {@code BossCapability#isBoss()} says whether this mob
 * is one of its bosses. Both methods are looked up once as method handles (checked against Brutal Bosses 8.7). If the
 * lookup fails (another version), one WARN line and the marker stays off. Marker id for the mob drop rules:
 * {@code brutalbosses:boss}.
 */
public final class BrutalBossesMarker {
    static final String CAP_ENTITY = "com.brutalbosses.entity.capability.BossCapEntity";
    static final String CAPABILITY = "com.brutalbosses.entity.capability.BossCapability";

    private final Class<?> capEntity;
    private final MethodHandle getBossCap;
    private final MethodHandle isBoss;

    private BrutalBossesMarker(Class<?> capEntity, MethodHandle getBossCap, MethodHandle isBoss) {
        this.capEntity = capEntity;
        this.getBossCap = getBossCap;
        this.isBoss = isBoss;
    }

    public static void register() {
        try {
            ClassLoader loader = BrutalBossesMarker.class.getClassLoader();
            Class<?> capEntity = Class.forName(CAP_ENTITY, false, loader);
            Class<?> capability = Class.forName(CAPABILITY, false, loader);
            MethodHandles.Lookup lookup = MethodHandles.publicLookup();
            MethodHandle getBossCap = lookup.findVirtual(capEntity, "getBossCap", MethodType.methodType(capability))
                    .asType(MethodType.methodType(Object.class, Object.class));
            MethodHandle isBoss = lookup.findVirtual(capability, "isBoss", MethodType.methodType(boolean.class))
                    .asType(MethodType.methodType(boolean.class, Object.class));
            BrutalBossesMarker marker = new BrutalBossesMarker(capEntity, getBossCap, isBoss);
            MobMarkers.register("brutalbosses", marker::marks);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            Constants.LOG.warn("Flaskborne: Brutal Bosses is installed, but its boss capability was not found ({}); its bosses "
                    + "count like normal mobs for the charges and the mob drop rules", e.toString());
        }
    }

    private static final List<MobMarkers.Mark> BOSS = List.of(MobMarkers.BRUTAL_BOSS);

    /** {@code brutalbosses:boss} for a Brutal Boss, an empty list for other mobs. */
    private List<MobMarkers.Mark> marks(LivingEntity entity) {
        if (!capEntity.isInstance(entity)) {
            return List.of();
        }
        try {
            Object cap = (Object) getBossCap.invokeExact((Object) entity);
            return cap != null && (boolean) isBoss.invokeExact(cap) ? BOSS : List.of();
        } catch (RuntimeException | Error e) {
            throw e;
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }
}
