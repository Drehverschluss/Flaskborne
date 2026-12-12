package com.drehverschluss.flaskborne.registry;

import java.util.Set;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.neoforged.neoforge.common.EffectCure;

/**
 * Display effect of a running flask ({@code flaskborne:life_recovery}, {@code flaskborne:mana_recovery}): beneficial, in
 * the colour of the flask's effect, does nothing itself (no ticks, no attributes). The server sets and removes it
 * ({@code drink/RecoveryDisplay}). No cures: milk and other cures must not remove it, it has to match the real effect.
 */
public final class RecoveryEffect extends MobEffect {
    public RecoveryEffect(int color) {
        super(MobEffectCategory.BENEFICIAL, color);
    }

    @Override
    public void fillEffectCures(Set<EffectCure> cures, MobEffectInstance effectInstance) {
        // none
    }
}
