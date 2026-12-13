package com.drehverschluss.flaskborne.flask;

import java.util.Locale;
import org.jetbrains.annotations.Nullable;

/**
 * The two variants of a flask (concept 2.4): over time ("flask", also with an instant part) and instant ("vial",
 * everything at once). Used by the affixes' {@code applies_to}.
 */
public enum FlaskVariant {
    OVERTIME,
    INSTANT;

    public String serializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** Instant if everything comes at once ({@code instant_share} 1 or no duration), otherwise over time. */
    public static FlaskVariant of(FlaskDefinition def) {
        return def.isInstant() || def.durationTicks() <= 0 ? INSTANT : OVERTIME;
    }

    @Nullable
    public static FlaskVariant byName(String name) {
        for (FlaskVariant variant : values()) {
            if (variant.serializedName().equalsIgnoreCase(name)) {
                return variant;
            }
        }
        return null;
    }
}
