package com.drehverschluss.flaskborne.compat.apotheosis;

import com.drehverschluss.flaskborne.charge.MobMarkers;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.LivingEntity;

/**
 * Boss marker for Apotheosis (only registered when Apotheosis is loaded; no compile dependency, phase 8 report 6.3):
 * invaders carry {@code apoth.boss} in the entity's persistent data ({@code Invader#BOSS_KEY}, Apotheosis 8.9.0), elites
 * {@code apoth.miniboss} ({@code Elite#MINIBOSS_KEY}; first a string with the elite id, later a boolean, so only the key is
 * checked, never its value). Marker ids for the mob drop rules: {@code apotheosis:invader} (boss) and
 * {@code apotheosis:elite} (miniboss). The persistent data is a NeoForge field of the entity, no NBT is written for the check.
 */
public final class ApotheosisMarker {
    static final String BOSS_KEY = "apoth.boss";
    static final String MINIBOSS_KEY = "apoth.miniboss";

    private ApotheosisMarker() {}

    public static void register() {
        MobMarkers.register("apotheosis", ApotheosisMarker::marks);
    }

    private static final List<MobMarkers.Mark> INVADER = List.of(MobMarkers.APOTHEOSIS_INVADER);
    private static final List<MobMarkers.Mark> ELITE = List.of(MobMarkers.APOTHEOSIS_ELITE);
    private static final List<MobMarkers.Mark> BOTH = List.of(MobMarkers.APOTHEOSIS_INVADER, MobMarkers.APOTHEOSIS_ELITE);

    /** {@code apotheosis:invader} and/or {@code apotheosis:elite}; an empty list for other mobs. */
    static List<MobMarkers.Mark> marks(LivingEntity entity) {
        CompoundTag data = entity.getPersistentData();
        if (data.isEmpty()) {
            return List.of();
        }
        boolean invader = data.contains(BOSS_KEY);
        boolean elite = data.contains(MINIBOSS_KEY);
        return invader ? (elite ? BOTH : INVADER) : elite ? ELITE : List.of();
    }
}
