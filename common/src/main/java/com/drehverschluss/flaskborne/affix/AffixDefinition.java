package com.drehverschluss.flaskborne.affix;

import com.drehverschluss.flaskborne.flask.FlaskDefinition;
import com.drehverschluss.flaskborne.flask.FlaskEffect;
import com.drehverschluss.flaskborne.flask.FlaskEffects;
import com.drehverschluss.flaskborne.flask.FlaskVariant;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.Dynamic;
import com.mojang.serialization.OptionalDynamic;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

/**
 * One affix from the datapack registry {@code flaskborne:affix} ({@code data/<namespace>/flaskborne/affix/<id>.json},
 * concept 9.9).
 *
 * <p>Read leniently (phase 8 report 2.1): the codec is {@link Codec#PASSTHROUGH}, so decoding never fails and one broken
 * file cannot take the whole registry with it. The common fields and the type's parameters are read from the raw data
 * and checked; an affix with {@link #problems()} stays in the registry as invalid (never drawn, the smithing recipe
 * refuses it, one WARN line per file when the server starts). Only broken JSON syntax still stops the loading
 * (vanilla behaviour of every datapack registry); {@code neoforge:conditions} removes a file completely.
 *
 * @param raw        the file as read (sent to the client as it is)
 * @param slot       prefix or suffix; null if missing or unknown
 * @param typeId     the {@code type} as written (or {@link #MISSING_TYPE})
 * @param type       the type, null if unknown
 * @param params     the type's parameters, null if they could not be read
 * @param min        lowest value (types with a value; NaN otherwise)
 * @param max        highest value
 * @param step       values are rounded to this step
 * @param weight     chance to be drawn, relative to the other affixes; 0 = never drawn
 * @param appliesTo  which flasks the affix fits
 * @param color      optional own RGB color of the tooltip lines and the template; without it the color of the slot from
 *                   the client config is used ({@code tooltip.prefixColor}, {@code tooltip.suffixColor}, phase 10)
 * @param model      optional own template model ({@code assets/<ns>/models/item/affix_template/<name>.json})
 * @param problems   everything that is wrong; empty = valid
 */
public record AffixDefinition(Dynamic<?> raw, @Nullable AffixSlot slot, ResourceLocation typeId, @Nullable AffixType<?> type,
                              @Nullable Object params, double min, double max, double step, int weight, AppliesTo appliesTo,
                              Optional<Integer> color, Optional<ResourceLocation> model, List<String> problems) {
    public static final ResourceLocation MISSING_TYPE = ResourceLocation.fromNamespaceAndPath("flaskborne", "missing");
    public static final Codec<AffixDefinition> CODEC = Codec.PASSTHROUGH.xmap(AffixDefinition::parse, AffixDefinition::raw);
    private static final Pattern COLOR = Pattern.compile("^#[0-9A-Fa-f]{6}$");

    /**
     * Which flasks an affix fits.
     *
     * @param effects  effect kinds ({@code flaskborne:life}); empty = all
     * @param variants over time and/or instant; both by default
     * @param minTier  lowest flask tier, 1 by default
     */
    public record AppliesTo(List<ResourceLocation> effects, Set<FlaskVariant> variants, int minTier) {
        public static final AppliesTo ALL = new AppliesTo(List.of(), EnumSet.allOf(FlaskVariant.class), 1);

        public boolean allVariants() {
            return variants.containsAll(EnumSet.allOf(FlaskVariant.class));
        }
    }

    // ------------------------------------------------------------------------------------------------ reading

    static AffixDefinition parse(Dynamic<?> d) {
        List<String> problems = new ArrayList<>();

        String slotText = d.get("slot").asString().result().orElse(null);
        AffixSlot slot = AffixSlot.byName(slotText);
        if (slot == null) {
            problems.add(slotText == null ? "'slot' is missing (prefix or suffix)"
                    : "'slot' must be prefix or suffix (is '" + slotText + "')");
        }

        String typeText = d.get("type").asString().result().orElse(null);
        ResourceLocation typeId = typeText == null ? null : ResourceLocation.tryParse(typeText);
        AffixType<?> type = AffixTypes.get(typeId);
        Object params = null;
        if (typeText == null) {
            problems.add("'type' is missing");
        } else if (type == null) {
            problems.add("unknown type '" + typeText + "' (known: "
                    + AffixTypes.all().stream().map(t -> t.id().toString()).toList() + ")");
        } else {
            if (slot != null && slot != type.slot()) {
                problems.add("type '" + type.id() + "' is a " + type.slot().getSerializedName() + " type, but 'slot' is '"
                        + slot.getSerializedName() + "'");
            }
            DataResult<?> read = type.params().codec().parse(d);
            if (read.result().isPresent()) {
                params = read.result().get();
                problems.addAll(type.problemsOf(params));
            } else {
                problems.add("parameters of type '" + type.id() + "': "
                        + read.error().map(DataResult.Error::message).orElse("not readable"));
            }
        }

        double min = Double.NaN;
        double max = Double.NaN;
        double step = Double.NaN;
        if (type != null && type.hasValue()) {
            min = number(d, "min", problems);
            max = number(d, "max", problems);
            step = number(d, "step", problems);
            if (!Double.isNaN(step) && !(step > 0)) {
                problems.add("'step' must be greater than 0 (is " + step + ")");
            }
            if (!Double.isNaN(min) && !Double.isNaN(max)) {
                if (max < min) {
                    problems.add("'max' (" + max + ") is less than 'min' (" + min + ")");
                }
                AffixType.ValueRange range = type.valueRange();
                if (min < range.min() || max > range.max()) {
                    problems.add("'min' and 'max' must lie between " + range.min() + " and " + range.max()
                            + " for type '" + type.id() + "' (are " + min + " and " + max + ")");
                }
            }
        }

        int weight = -1;
        OptionalDynamic<?> weightField = d.get("weight");
        if (weightField.result().isEmpty()) {
            problems.add("'weight' is missing (0 or more; 0 = never drawn)");
        } else {
            Optional<Number> n = weightField.asNumber().result();
            if (n.isEmpty() || n.get().doubleValue() != Math.rint(n.get().doubleValue())) {
                problems.add("'weight' must be a whole number");
            } else if (n.get().intValue() < 0) {
                problems.add("'weight' must be 0 or more (is " + n.get().intValue() + ")");
            } else {
                weight = n.get().intValue();
            }
        }

        AppliesTo appliesTo = appliesTo(d.get("applies_to"), problems);

        // optional since phase 10: without it the slot color of the client config counts
        Optional<Integer> color = Optional.empty();
        if (d.get("color").result().isPresent()) {
            String colorText = d.get("color").asString().result().orElse(null);
            if (colorText == null || !COLOR.matcher(colorText).matches()) {
                problems.add("'color' must be #RRGGBB (is '" + (colorText != null ? colorText
                        : String.valueOf(d.get("color").result().get().getValue())) + "')");
            } else {
                color = Optional.of(Integer.parseInt(colorText.substring(1), 16));
            }
        }

        Optional<ResourceLocation> model = Optional.empty();
        if (d.get("model").result().isPresent()) {
            String modelText = d.get("model").asString().result().orElse(null);
            ResourceLocation id = modelText == null ? null : ResourceLocation.tryParse(modelText);
            if (id == null) {
                problems.add("'model' must be a model id like flaskborne:item/affix_template/prefix (is '" + modelText + "')");
            } else {
                model = Optional.of(id);
            }
        }

        return new AffixDefinition(d, slot, typeId == null ? MISSING_TYPE : typeId, type, params, min, max, step, weight,
                appliesTo, color, model, List.copyOf(problems));
    }

    private static double number(Dynamic<?> d, String field, List<String> problems) {
        OptionalDynamic<?> value = d.get(field);
        if (value.result().isEmpty()) {
            problems.add("'" + field + "' is missing (this type has a value: min, max and step are needed)");
            return Double.NaN;
        }
        Optional<Number> n = value.asNumber().result();
        if (n.isEmpty() || !Double.isFinite(n.get().doubleValue())) {
            problems.add("'" + field + "' must be a number");
            return Double.NaN;
        }
        return n.get().doubleValue();
    }

    private static AppliesTo appliesTo(OptionalDynamic<?> field, List<String> problems) {
        if (field.result().isEmpty()) {
            return AppliesTo.ALL;
        }
        Dynamic<?> a = field.result().get();
        if (a.asMapOpt().result().isEmpty()) {
            problems.add("'applies_to' must be an object");
            return AppliesTo.ALL;
        }
        List<ResourceLocation> effects = new ArrayList<>();
        if (a.get("effects").result().isPresent()) {
            Optional<List<String>> list = a.get("effects").asStreamOpt().result()
                    .map(s -> s.map(x -> x.asString().result().orElse("?")).toList());
            if (list.isEmpty()) {
                problems.add("'applies_to.effects' must be a list of effect ids");
            } else {
                for (String text : list.get()) {
                    ResourceLocation id = text == null ? null : ResourceLocation.tryParse(text);
                    FlaskEffect effect = id == null ? null : FlaskEffects.get(id);
                    if (effect == null) {
                        problems.add("'applies_to.effects': unknown effect '" + text + "' (known: "
                                + FlaskEffects.all().stream().map(x -> x.id().toString()).toList() + ")");
                    } else if (!effects.contains(id)) {
                        effects.add(id);
                    }
                }
                if (list.get().isEmpty()) {
                    problems.add("'applies_to.effects' is empty (leave it out for all effects)");
                }
            }
        }
        Set<FlaskVariant> variants = EnumSet.noneOf(FlaskVariant.class);
        if (a.get("variants").result().isPresent()) {
            Optional<List<String>> list = a.get("variants").asStreamOpt().result()
                    .map(s -> s.map(x -> x.asString().result().orElse("?")).toList());
            if (list.isEmpty()) {
                problems.add("'applies_to.variants' must be a list (overtime, instant)");
            } else {
                for (String name : list.get()) {
                    FlaskVariant variant = FlaskVariant.byName(name);
                    if (variant == null) {
                        problems.add("'applies_to.variants': unknown variant '" + name + "' (overtime or instant)");
                    } else {
                        variants.add(variant);
                    }
                }
                if (list.get().isEmpty()) {
                    problems.add("'applies_to.variants' is empty (leave it out for both)");
                }
            }
        } else {
            variants = EnumSet.allOf(FlaskVariant.class);
        }
        int minTier = 1;
        if (a.get("min_tier").result().isPresent()) {
            Optional<Number> n = a.get("min_tier").asNumber().result();
            if (n.isEmpty() || n.get().intValue() < 1 || n.get().doubleValue() != Math.rint(n.get().doubleValue())) {
                problems.add("'applies_to.min_tier' must be a whole number of 1 or more");
            } else {
                minTier = n.get().intValue();
            }
        }
        return new AppliesTo(List.copyOf(effects), variants.isEmpty() ? EnumSet.allOf(FlaskVariant.class) : variants, minTier);
    }

    // ------------------------------------------------------------------------------------------------ rules

    public boolean isValid() {
        return problems.isEmpty();
    }

    /** Valid and with a weight above 0: can come from loot, the creative tab and templates without an affix. */
    public boolean drawable() {
        return isValid() && weight > 0;
    }

    /** Does the type have a value (min, max, step)? */
    public boolean hasValue() {
        return type != null && type.hasValue();
    }

    /**
     * The value of a roll (0 to 1): {@code min + roll x (max - min)}, rounded to {@code step} and kept between min and
     * max. NaN for a type without a value. A pack that changes the range changes the value of existing flasks too.
     */
    public double value(float roll) {
        if (!hasValue() || Double.isNaN(min) || Double.isNaN(max)) {
            return Double.NaN;
        }
        double raw = min + Mth.clamp(roll, 0F, 1F) * (max - min);
        double rounded = step > 0 ? Math.round(raw / step) * step : raw;
        return Mth.clamp(rounded, min, max);
    }

    /** Why the affix does not fit this flask (a restriction line), or null if it fits. */
    @Nullable
    public Component misfit(FlaskDefinition def) {
        if (!appliesTo.effects().isEmpty() && !appliesTo.effects().contains(def.effect())) {
            return effectRestriction();
        }
        if (!appliesTo.variants().contains(FlaskVariant.of(def))) {
            return variantRestriction();
        }
        if (def.tier() < appliesTo.minTier()) {
            return tierRestriction();
        }
        return null;
    }

    /** The restriction lines of {@code applies_to} (template tooltip); empty if the affix fits every flask. */
    public List<Component> restrictions() {
        List<Component> out = new ArrayList<>();
        if (!appliesTo.allVariants()) {
            out.add(variantRestriction());
        }
        if (!appliesTo.effects().isEmpty()) {
            out.add(effectRestriction());
        }
        if (appliesTo.minTier() > 1) {
            out.add(tierRestriction());
        }
        return out;
    }

    private MutableComponent variantRestriction() {
        String variant = appliesTo.variants().iterator().next().serializedName();
        return Component.translatable("tooltip.flaskborne.affix.only_" + variant).withStyle(ChatFormatting.GRAY);
    }

    private MutableComponent effectRestriction() {
        List<Component> names = appliesTo.effects().stream().map(AffixTexts::effectFlasks).toList();
        return Component.translatable("tooltip.flaskborne.affix.only_effects", AffixTexts.list(names))
                .withStyle(ChatFormatting.GRAY);
    }

    private MutableComponent tierRestriction() {
        return Component.translatable("tooltip.flaskborne.affix.only_tier", appliesTo.minTier()).withStyle(ChatFormatting.GRAY);
    }
}
