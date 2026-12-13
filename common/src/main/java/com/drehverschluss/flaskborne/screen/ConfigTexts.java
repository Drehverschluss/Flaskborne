package com.drehverschluss.flaskborne.screen;

import com.drehverschluss.flaskborne.config.ConfigKey;
import com.drehverschluss.flaskborne.config.ConfigSpec;
import com.drehverschluss.flaskborne.config.ConfigValues;
import com.drehverschluss.flaskborne.config.FlaskborneClientConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/**
 * Names and tooltips of the settings, by the place of the key in the file (from Hudscope, same author, MIT). Language keys:
 * {@code config.flaskborne.section.<section>}, {@code config.flaskborne.<section>.<name>} and {@code ....tooltip},
 * {@code config.flaskborne.value.<enum class>.<constant>}. A key without texts shows its name and its English comment.
 */
final class ConfigTexts {
    static final String PREFIX = "config.flaskborne.";

    private ConfigTexts() {}

    static MutableComponent text(String key, Object... args) {
        return Component.translatable(PREFIX + key, args);
    }

    static Component section(ConfigSpec.Section section) {
        return Component.translatableWithFallback(PREFIX + "section." + section.name(), section.name());
    }

    static Component name(ConfigKey<?> key) {
        return Component.translatableWithFallback(PREFIX + key.dotted(), key.name());
    }

    /** What the setting does, its default and, while it does nothing, the reason. */
    static MutableComponent tooltip(ConfigKey<?> key, Component inactive) {
        MutableComponent tooltip = Component.translatableWithFallback(PREFIX + key.dotted() + ".tooltip", String.join(" ", key.comment()));
        Component standard = defaultValue(key);
        if (standard != null) {
            tooltip.append("\n").append(text("default", standard).withStyle(ChatFormatting.GRAY));
        }
        if (inactive != null) {
            tooltip.append("\n").append(inactive.copy().withStyle(ChatFormatting.YELLOW));
        }
        return tooltip;
    }

    private static Component defaultValue(ConfigKey<?> key) {
        return switch (key) {
            case ConfigKey.Bool k -> k.defaultValue() ? CommonComponents.OPTION_ON : CommonComponents.OPTION_OFF;
            case ConfigKey.Choice<?> k -> choice(k.defaultValue());
            case ConfigKey.Int k -> Component.literal(String.valueOf(k.defaultValue()));
            case ConfigKey.Color k -> Component.literal(ConfigKey.Color.format(k.defaultValue())).withColor(k.defaultValue());
            default -> null;
        };
    }

    static Component choice(Enum<?> value) {
        return Component.translatableWithFallback(PREFIX + "value." + value.getDeclaringClass().getSimpleName() + "." + value.name(),
                value.name());
    }

    /** Why the setting does nothing right now, null: it works. */
    static Component inactive(ConfigKey<?> key, ConfigValues values) {
        if (key.section().equals(FlaskborneClientConfig.HUD) && key != FlaskborneClientConfig.ENABLED
                && !values.get(FlaskborneClientConfig.ENABLED)) {
            return text("inactive.hud");
        }
        return null;
    }
}
