package com.drehverschluss.flaskborne.affix;

import com.drehverschluss.flaskborne.Constants;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Unit;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import org.jetbrains.annotations.Nullable;

/**
 * The fixed affix types (concept 9.9): a plain map from type id to {@link AffixType}, no registry of its own. Values in
 * the files are written the way the player reads them (percent as 10 to 20, not 0.1); the type converts them when it
 * works (phases 10 and 11).
 */
public final class AffixTypes {
    private static final Map<ResourceLocation, AffixType<?>> TYPES = new LinkedHashMap<>();

    /** Parameters of {@code instant_share}: percent less amount for the instant part (20 = 20 %). */
    public record InstantShare(float amountPenalty) {
        static final MapCodec<InstantShare> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Codec.FLOAT.fieldOf("amount_penalty").forGetter(InstantShare::amountPenalty)
        ).apply(i, InstantShare::new));
    }

    /** Parameters of {@code low_life_instant}: life share below which a sip is instant (0.35), percent less amount. */
    public record LowLifeInstant(float threshold, float amountPenalty) {
        static final MapCodec<LowLifeInstant> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Codec.FLOAT.fieldOf("threshold").forGetter(LowLifeInstant::threshold),
                Codec.FLOAT.fieldOf("amount_penalty").forGetter(LowLifeInstant::amountPenalty)
        ).apply(i, LowLifeInstant::new));
    }

    /** Parameters of {@code cleanse}: the effects (a mob effect tag) and whether the player is immune in the window. */
    public record Cleanse(TagKey<MobEffect> cleanse, boolean immune) {
        static final MapCodec<Cleanse> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                TagKey.hashedCodec(Registries.MOB_EFFECT).fieldOf("cleanse").forGetter(Cleanse::cleanse),
                Codec.BOOL.optionalFieldOf("immune", true).forGetter(Cleanse::immune)
        ).apply(i, Cleanse::new));
    }

    /**
     * Parameters of {@code attribute}: attribute, operation and the factor from the value in the file to the modifier
     * amount ({@code scale}, default 0.01: 10 means +10 % or +0.1).
     */
    public record AttributeBonus(Holder<Attribute> attribute, AttributeModifier.Operation operation, double scale) {
        static final MapCodec<AttributeBonus> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                BuiltInRegistries.ATTRIBUTE.holderByNameCodec().fieldOf("attribute").forGetter(AttributeBonus::attribute),
                AttributeModifier.Operation.CODEC.fieldOf("operation").forGetter(AttributeBonus::operation),
                Codec.DOUBLE.optionalFieldOf("scale", 0.01).forGetter(AttributeBonus::scale)
        ).apply(i, AttributeBonus::new));

        /** The value is shown with "%" unless it is a flat amount ({@code add_value} with {@code scale} 1). */
        boolean flat() {
            return operation == AttributeModifier.Operation.ADD_VALUE && scale == 1;
        }
    }

    /** Parameters of {@code damage_reduction}: damage types that are not reduced. */
    public record DamageReduction(TagKey<DamageType> exclude) {
        static final MapCodec<DamageReduction> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                TagKey.hashedCodec(Registries.DAMAGE_TYPE).optionalFieldOf("exclude", DamageTypeTags.BYPASSES_INVULNERABILITY)
                        .forGetter(DamageReduction::exclude)
        ).apply(i, DamageReduction::new));
    }

    private static final MapCodec<Unit> NONE = MapCodec.unit(Unit.INSTANCE);

    // ---------------------------------------------------------------- prefixes (concept 9.3)
    public static final AffixType<Unit> AMOUNT = simple("amount", AffixSlot.PREFIX, -100, 1000);
    public static final AffixType<Unit> RECOVERY_RATE = simple("recovery_rate", AffixSlot.PREFIX, 0, 1000);
    public static final AffixType<InstantShare> INSTANT_SHARE = register(new AffixType<>(Constants.id("instant_share"),
            AffixSlot.PREFIX, InstantShare.CODEC, new AffixType.ValueRange(0, 100),
            p -> percent("amount_penalty", p.amountPenalty()),
            (p, value, r) -> new Object[] {value, format(p.amountPenalty())},
            p -> base("instant_share") + ".desc"));
    public static final AffixType<Unit> MAX_CHARGES = simple("max_charges", AffixSlot.PREFIX, 0, 10000);
    public static final AffixType<Unit> CHARGES_PER_USE = simple("charges_per_use", AffixSlot.PREFIX, 0, 100);
    public static final AffixType<Unit> CHARGE_GAIN = simple("charge_gain", AffixSlot.PREFIX, 0, 1000);
    public static final AffixType<Unit> CHARGE_REGEN = simple("charge_regen", AffixSlot.PREFIX, 0, 10000);
    public static final AffixType<LowLifeInstant> LOW_LIFE_INSTANT = register(new AffixType<>(Constants.id("low_life_instant"),
            AffixSlot.PREFIX, LowLifeInstant.CODEC, null,
            p -> {
                List<String> out = new ArrayList<>(percent("amount_penalty", p.amountPenalty()));
                if (!(p.threshold() > 0 && p.threshold() < 1)) {
                    out.add("'threshold' must be above 0 and below 1 (share of max life, 0.35 = 35 %; is " + p.threshold() + ")");
                }
                return out;
            },
            (p, value, r) -> new Object[] {format(p.threshold() * 100.0), format(p.amountPenalty())},
            p -> base("low_life_instant") + ".desc"));

    // ---------------------------------------------------------------- suffixes (concept 9.4)
    public static final AffixType<Cleanse> CLEANSE = register(new AffixType<>(Constants.id("cleanse"), AffixSlot.SUFFIX,
            Cleanse.CODEC, null, p -> List.of(),
            (p, value, r) -> new Object[] {AffixTexts.effectList(p.cleanse(), r)},
            p -> base("cleanse") + (p.immune() ? ".desc" : ".desc.remove_only")));
    public static final AffixType<Unit> EXTINGUISH = register(new AffixType<>(Constants.id("extinguish"), AffixSlot.SUFFIX,
            NONE, null, p -> List.of(), (p, value, r) -> new Object[0], p -> base("extinguish") + ".desc"));
    public static final AffixType<AttributeBonus> ATTRIBUTE = register(new AffixType<>(Constants.id("attribute"), AffixSlot.SUFFIX,
            AttributeBonus.CODEC, new AffixType.ValueRange(-1_000_000, 1_000_000),
            p -> p.scale() > 0 && Double.isFinite(p.scale()) ? List.of()
                    : List.of("'scale' must be greater than 0 (is " + p.scale() + ")"),
            (p, value, r) -> new Object[] {value, Component.translatable(p.attribute().value().getDescriptionId())},
            p -> base("attribute") + (p.flat() ? ".desc.flat" : ".desc")));
    public static final AffixType<DamageReduction> DAMAGE_REDUCTION = register(new AffixType<>(Constants.id("damage_reduction"),
            AffixSlot.SUFFIX, DamageReduction.CODEC, new AffixType.ValueRange(0, 100), p -> List.of(),
            (p, value, r) -> new Object[] {value}, p -> base("damage_reduction") + ".desc"));

    private AffixTypes() {}

    public static synchronized <P> AffixType<P> register(AffixType<P> type) {
        if (TYPES.putIfAbsent(type.id(), type) != null) {
            throw new IllegalArgumentException("Affix type " + type.id() + " is already registered");
        }
        return type;
    }

    @Nullable
    public static AffixType<?> get(@Nullable ResourceLocation id) {
        return id == null ? null : TYPES.get(id);
    }

    public static Collection<AffixType<?>> all() {
        return Collections.unmodifiableCollection(TYPES.values());
    }

    /** A type with a value and no parameters, text argument = the value. */
    private static AffixType<Unit> simple(String path, AffixSlot slot, double min, double max) {
        return register(new AffixType<>(Constants.id(path), slot, NONE, new AffixType.ValueRange(min, max),
                p -> List.of(), (p, value, r) -> new Object[] {value}, p -> base(path) + ".desc"));
    }

    private static String base(String path) {
        return "affix_type." + Constants.MOD_ID + "." + path;
    }

    private static List<String> percent(String field, float value) {
        return value >= 0 && value <= 100 ? List.of()
                : List.of("'" + field + "' must be between 0 and 100 (percent; is " + value + ")");
    }

    private static String format(double value) {
        return AffixTexts.format(value);
    }
}
