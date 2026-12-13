package com.drehverschluss.flaskborne.config;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;

/**
 * One value of a Flaskborne config file: where in the file it is ({@code section.name}), its default, its comment and
 * what is allowed. Code reads values only through these keys ({@link FlaskborneServerConfig}); {@link ConfigReader}
 * uses the rest to check and write the JSON file.
 * <p>
 * Adapted from the JSON config of Hudscope and Stormcaller (same author, MIT). Unlike there, a value out of range is
 * not moved to the nearest allowed value: it falls back to the default (with a warning), like a value of the wrong type.
 *
 * @param <T> type of the value
 */
public abstract class ConfigKey<T> {
    private final String section;
    private final String name;
    private final T defaultValue;
    private final List<String> comment;

    private ConfigKey(String section, String name, T defaultValue, String... comment) {
        this.section = section;
        this.name = name;
        this.defaultValue = defaultValue;
        this.comment = List.of(comment);
    }

    public String section() {
        return section;
    }

    public String name() {
        return name;
    }

    public T defaultValue() {
        return defaultValue;
    }

    /** Comment lines of this key (without default and range). */
    public List<String> comment() {
        return comment;
    }

    /** {@code section.name}, for log lines. */
    public String dotted() {
        return section + "." + name;
    }

    /** "Default 2, range 0 to 10000." and the like, the last sentence of the comment in the file. */
    public abstract String defaultAndRange();

    /** The value as JSON. */
    public abstract JsonElement toJson(T value);

    /**
     * Reads a value of the file.
     *
     * @return the value to use and, if it had to be changed, why (null when the value was fine)
     */
    public abstract Checked<T> read(JsonElement element);

    /** The value as text, for log lines. */
    public String show(T value) {
        return String.valueOf(value);
    }

    @Override
    public String toString() {
        return dotted();
    }

    /**
     * Result of {@link #read}.
     *
     * @param value   the value to use
     * @param message why it differs from the file, null if the value in the file was used as it is
     */
    public record Checked<T>(T value, String message) {
        static <T> Checked<T> ok(T value) {
            return new Checked<>(value, null);
        }

        static <T> Checked<T> warn(T value, String message) {
            return new Checked<>(value, message);
        }
    }

    Checked<T> wrongType(JsonElement element, String expected) {
        return Checked.warn(defaultValue, dotted() + " = " + element + " is not " + expected + ", using the default "
                + show(defaultValue));
    }

    private static JsonPrimitive primitive(JsonElement element) {
        return element != null && element.isJsonPrimitive() ? element.getAsJsonPrimitive() : null;
    }

    public static final class Bool extends ConfigKey<Boolean> {
        public Bool(String section, String name, boolean defaultValue, String... comment) {
            super(section, name, defaultValue, comment);
        }

        @Override
        public String defaultAndRange() {
            return "Default " + defaultValue() + ".";
        }

        @Override
        public JsonElement toJson(Boolean value) {
            return new JsonPrimitive(value);
        }

        @Override
        public Checked<Boolean> read(JsonElement element) {
            JsonPrimitive p = primitive(element);
            return p != null && p.isBoolean() ? Checked.ok(p.getAsBoolean()) : wrongType(element, "true or false");
        }
    }

    public static final class Int extends ConfigKey<Integer> {
        private final int min;
        private final int max;
        private int sliderMin;
        private int sliderMax;

        public Int(String section, String name, int defaultValue, int min, int max, String... comment) {
            super(section, name, defaultValue, comment);
            if (defaultValue < min || defaultValue > max) {
                throw new IllegalArgumentException("Default of " + section + "." + name + " is out of its range");
            }
            this.min = min;
            this.max = max;
            this.sliderMin = min;
            this.sliderMax = max;
        }

        public int min() {
            return min;
        }

        public int max() {
            return max;
        }

        /** The useful part of a large range for the slider of the config screen (values of the file beyond it are kept). */
        public Int slider(int from, int to) {
            sliderMin = from;
            sliderMax = to;
            return this;
        }

        public int sliderMin() {
            return sliderMin;
        }

        public int sliderMax() {
            return sliderMax;
        }

        @Override
        public String defaultAndRange() {
            return "Default " + defaultValue() + ", range " + min + " to " + max + ".";
        }

        @Override
        public JsonElement toJson(Integer value) {
            return new JsonPrimitive(value);
        }

        @Override
        public Checked<Integer> read(JsonElement element) {
            JsonPrimitive p = primitive(element);
            if (p == null || !p.isNumber()) {
                return wrongType(element, "a whole number");
            }
            BigDecimal number;
            try {
                number = p.getAsBigDecimal();
            } catch (NumberFormatException e) {
                // NaN, Infinity (lenient JSON)
                return wrongType(element, "a whole number");
            }
            if (number.stripTrailingZeros().scale() > 0) {
                return wrongType(element, "a whole number");
            }
            if (number.compareTo(BigDecimal.valueOf(min)) < 0 || number.compareTo(BigDecimal.valueOf(max)) > 0) {
                return Checked.warn(defaultValue(), dotted() + " = " + number.toPlainString() + " is out of range " + min
                        + " to " + max + ", using the default " + defaultValue());
            }
            return Checked.ok(number.intValueExact());
        }
    }

    /**
     * An RGB color, written as {@code "#RRGGBB"} (read ignoring case; a value without "#" or with another length falls back
     * to the default with a warning).
     */
    public static final class Color extends ConfigKey<Integer> {
        public Color(String section, String name, int defaultValue, String... comment) {
            super(section, name, defaultValue & 0xFFFFFF, comment);
        }

        /** The color of {@code "#RRGGBB"}, or null if the text is not such a color. */
        public static Integer parse(String text) {
            if (text == null || text.length() != 7 || text.charAt(0) != '#') {
                return null;
            }
            for (int i = 1; i < 7; i++) {
                if (Character.digit(text.charAt(i), 16) < 0) {
                    return null;
                }
            }
            return Integer.parseInt(text.substring(1), 16);
        }

        /** {@code "#RRGGBB"} in capital letters. */
        public static String format(int rgb) {
            return String.format(java.util.Locale.ROOT, "#%06X", rgb & 0xFFFFFF);
        }

        @Override
        public String defaultAndRange() {
            return "Default " + format(defaultValue()) + " (#RRGGBB).";
        }

        @Override
        public JsonElement toJson(Integer value) {
            return new JsonPrimitive(format(value));
        }

        @Override
        public Checked<Integer> read(JsonElement element) {
            JsonPrimitive p = primitive(element);
            if (p == null || !p.isString()) {
                return wrongType(element, "a color like \"#E8B04A\"");
            }
            Integer rgb = parse(p.getAsString());
            return rgb != null ? Checked.ok(rgb) : wrongType(element, "a color like \"#E8B04A\"");
        }

        @Override
        public String show(Integer value) {
            return format(value);
        }
    }

    /** An enum value, written with the name of the constant (read ignoring case). From Hudscope. */
    public static final class Choice<E extends Enum<E>> extends ConfigKey<E> {
        private final List<E> allowed;

        public Choice(String section, String name, E defaultValue, String... comment) {
            super(section, name, defaultValue, comment);
            this.allowed = Arrays.asList(defaultValue.getDeclaringClass().getEnumConstants());
        }

        public List<E> allowed() {
            return allowed;
        }

        private String names() {
            return String.join(", ", allowed.stream().map(Enum::name).toList());
        }

        @Override
        public String defaultAndRange() {
            return "Default " + defaultValue().name() + ", allowed: " + names() + ".";
        }

        @Override
        public JsonElement toJson(E value) {
            return new JsonPrimitive(value.name());
        }

        @Override
        public Checked<E> read(JsonElement element) {
            JsonPrimitive p = primitive(element);
            if (p == null || !p.isString()) {
                return wrongType(element, "one of " + names());
            }
            String text = p.getAsString();
            for (E option : allowed) {
                // other spelling (case): the value counts, the file is written with the right spelling
                if (option.name().equalsIgnoreCase(text)) {
                    return Checked.ok(option);
                }
            }
            return Checked.warn(defaultValue(), dotted() + " = \"" + text + "\" is not one of " + names() + ", using the default "
                    + defaultValue().name());
        }

        @Override
        public String show(E value) {
            return value.name();
        }
    }
}
