package com.drehverschluss.flaskborne.compat.apotheosis;

import com.drehverschluss.flaskborne.charge.MobMarkers;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.LivingEntity;

/**
 * Boss marker for Apotheosis (only registered when Apotheosis is loaded; no compile dependency, phase 8 report 6.3):
 * invaders carry {@code apoth.boss} in the entity's persistent data ({@code Invader#BOSS_KEY}, Apotheosis 8.9.0), elites
 * {@code apoth.miniboss} ({@code Elite#MINIBOSS_KEY}; first a string with the elite id, later a boolean, so only the key is
 * checked, never its value). The persistent data is a NeoForge field of the entity, no NBT is written for the check.
 */
public final class ApotheosisMarker {
    static final String BOSS_KEY = "apoth.boss";
    static final String MINIBOSS_KEY = "apoth.miniboss";

    private ApotheosisMarker() {}

    public static void register() {
        MobMarkers.register("apotheosis", ApotheosisMarker::kind);
    }

    static MobMarkers.Kind kind(LivingEntity entity) {
        CompoundTag data = entity.getPersistentData();
        if (data.isEmpty()) {
            return null;
        }
        if (data.contains(BOSS_KEY)) {
            return MobMarkers.Kind.BOSS;
        }
        return data.contains(MINIBOSS_KEY) ? MobMarkers.Kind.MINIBOSS : null;
    }
}
