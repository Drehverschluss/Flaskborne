package com.drehverschluss.flaskborne.flask;

import com.drehverschluss.flaskborne.Constants;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

/**
 * The known effect kinds. The order of registration is also the sort order (creative tab, JEI): life first, then mana.
 * Later utility effects are added with {@link #register}.
 */
public final class FlaskEffects {
    private static final Map<ResourceLocation, FlaskEffect> EFFECTS = new LinkedHashMap<>();

    public static final FlaskEffect LIFE = register(new FlaskEffect(Constants.id("life"), null));
    /** Mana flasks only work with RunelessRPG installed. */
    public static final FlaskEffect MANA = register(new FlaskEffect(Constants.id("mana"), "runelessrpg"));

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
