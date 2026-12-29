package com.drehverschluss.flaskborne.flask;

import com.drehverschluss.flaskborne.Constants;
import com.drehverschluss.flaskborne.platform.Services;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

/**
 * The known effect kinds. The order of registration is also the sort order (creative tab, JEI): life first, then mana.
 * Later utility effects are added with {@link #register}.
 */
public final class FlaskEffects {
    private static final Map<ResourceLocation, FlaskEffect> EFFECTS = new LinkedHashMap<>();

    /**
     * Life: {@code player.heal}, share of {@code player.getMaxHealth()}, so every bonus and malus on healing applies (Spell Engine healing_taken, Apothic
     * healing_received, anti-heal effects of bosses; phase 1 report 5). Never setHealth.
     */
    public static final FlaskEffect LIFE = register(new FlaskEffect(Constants.id("life"), List.of(), 0xFFE0303A,
            (player, amount) -> player.heal((float) amount), player -> player.getMaxHealth()));
    /** The mana mods a mana flask can fill, in the order of the pools ({@code Services.MANA}). */
    public static final List<String> MANA_MODS = List.of("runelessrpg", "irons_spellbooks", "ars_nouveau");
    /** Mana flasks need one of {@link #MANA_MODS} (through {@code Services.MANA}). */
    public static final FlaskEffect MANA = register(new FlaskEffect(Constants.id("mana"), MANA_MODS, 0xFF3A6CF0,
            (player, amount) -> Services.MANA.giveMana(player, amount), new FlaskEffect.Maximum() {
                @Override
                public double of(Player player) {
                    return Services.MANA.maxMana(player);
                }

                @Override
                public double displayFactor() {
                    return Services.MANA.displayFactor();
                }
            }));

    private FlaskEffects() {}

    public static synchronized FlaskEffect register(FlaskEffect effect) {
        if (EFFECTS.putIfAbsent(effect.id(), effect) != null) {
            throw new IllegalArgumentException("Flask effect " + effect.id() + " is already registered");
        }
        return effect;
    }

    @Nullable
    public static FlaskEffect get(ResourceLocation id) {
        return EFFECTS.get(id);
    }

    public static Collection<FlaskEffect> all() {
        return Collections.unmodifiableCollection(EFFECTS.values());
    }

    /** Position in the registration order, for sorting; unknown effects sort last. */
    public static int order(ResourceLocation id) {
        int i = 0;
        for (ResourceLocation key : EFFECTS.keySet()) {
            if (key.equals(id)) {
                return i;
            }
            i++;
        }
        return Integer.MAX_VALUE;
    }
}
