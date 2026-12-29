package com.drehverschluss.flaskborne.flask;

import com.drehverschluss.flaskborne.Constants;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Rarity;
import org.jetbrains.annotations.Nullable;

/**
 * One flask definition from the datapack registry {@code flaskborne:flask}
 * ({@code data/<namespace>/flaskborne/flask/<id>.json}).
 *
 * <p>A codec error in a datapack registry stops the whole world from loading. So the codec reads every field leniently:
 * a missing or unreadable field becomes a "missing" marker instead of an error, and {@link #problems()} checks the
 * values afterwards. A definition with problems counts as invalid (like a missing definition): the flask shows as
 * "Unknown Flask" and nothing changes its charges. Only broken JSON syntax still stops the loading (vanilla behaviour).
 *
 * @param effect        effect kind ({@link FlaskEffects}), e.g. {@code flaskborne:life}
 * @param tier          tier, 1 and up
 * @param maxCharges    charges when full (before quality)
 * @param chargesPerUse charges one sip costs (quality does not change it)
 * @param amount        fixed part one sip restores (before quality), 0 or more
 * @param amountPercent part of the player's maximum (life, mana) one sip restores, 0 to 1 (before quality); the maximum
 *                      is read at the moment of the sip. A sip restores {@code (amount + amountPercent x maximum) x
 *                      (1 + quality / 100)}; at least one of {@code amount} and {@code amount_percent} is above 0
 * @param durationTicks ticks over which the part that is not instant is given; 0 = everything instant
 * @param instantShare  share of the amount given at once (0 = all over time, 1 = all instant)
 * @param model         item model, e.g. {@code flaskborne:item/flask/life_overtime_t1}
 *                      ({@code assets/<ns>/models/item/flask/<id>.json})
 * @param rarityName    optional: name of an item rarity ({@code common}, {@code uncommon}, {@code rare}, {@code epic} or
 *                      one added by a mod through NeoForge's enum extension); empty = by tier ({@link #rarity()}). A name
 *                      that is not known only gives a warning ({@link #warnings()}), the definition stays valid.
 */
public record FlaskDefinition(ResourceLocation effect, int tier, int maxCharges, int chargesPerUse, float amount,
                              float amountPercent, int durationTicks, float instantShare, ResourceLocation model,
                              String rarityName) {
    /** Marker for a missing or unreadable id field. */
    public static final ResourceLocation MISSING_ID = Constants.id("missing");
    /** Marker for a missing or unreadable whole-number field. */
    public static final int MISSING_INT = Integer.MIN_VALUE;

    public static final Codec<FlaskDefinition> CODEC = RecordCodecBuilder.create(i -> i.group(
            ResourceLocation.CODEC.lenientOptionalFieldOf("effect", MISSING_ID).forGetter(FlaskDefinition::effect),
            Codec.INT.lenientOptionalFieldOf("tier", MISSING_INT).forGetter(FlaskDefinition::tier),
            Codec.INT.lenientOptionalFieldOf("max_charges", MISSING_INT).forGetter(FlaskDefinition::maxCharges),
            Codec.INT.lenientOptionalFieldOf("charges_per_use", MISSING_INT).forGetter(FlaskDefinition::chargesPerUse),
            Codec.FLOAT.lenientOptionalFieldOf("amount", Float.NaN).forGetter(FlaskDefinition::amount),
            Codec.FLOAT.lenientOptionalFieldOf("amount_percent", Float.NaN).forGetter(FlaskDefinition::amountPercent),
            Codec.INT.lenientOptionalFieldOf("duration_ticks", MISSING_INT).forGetter(FlaskDefinition::durationTicks),
            Codec.FLOAT.lenientOptionalFieldOf("instant_share", Float.NaN).forGetter(FlaskDefinition::instantShare),
            ResourceLocation.CODEC.lenientOptionalFieldOf("model", MISSING_ID).forGetter(FlaskDefinition::model),
            Codec.STRING.lenientOptionalFieldOf("rarity", "").forGetter(FlaskDefinition::rarityName)
    ).apply(i, FlaskDefinition::new));

    /** Everything that is wrong with this definition; empty = valid. */
    public List<String> problems() {
        List<String> out = new ArrayList<>();
        if (effect.equals(MISSING_ID)) {
            out.add("'effect' is missing or not an id");
        } else {
            FlaskEffect kind = FlaskEffects.get(effect);
            if (kind == null) {
                out.add("unknown effect '" + effect + "' (known: "
                        + FlaskEffects.all().stream().map(e -> e.id().toString()).toList() + ")");
            } else if (!kind.available()) {
                out.add("effect '" + effect + "' needs one of the mods " + String.join(", ", kind.requiredMods()) + ", none is installed");
            }
        }
        positive(out, "tier", tier);
        positive(out, "max_charges", maxCharges);
        positive(out, "charges_per_use", chargesPerUse);
        if (Float.isNaN(amount)) {
            out.add("'amount' is missing or not a number");
        } else if (amount < 0 || Float.isInfinite(amount)) {
            out.add("'amount' must be 0 or more (is " + amount + ")");
        }
        if (Float.isNaN(amountPercent)) {
            out.add("'amount_percent' is missing or not a number");
        } else if (amountPercent < 0 || amountPercent > 1) {
            out.add("'amount_percent' must be between 0 and 1 (is " + amountPercent + ")");
        }
        if (amount == 0 && amountPercent == 0) {
            out.add("'amount' and 'amount_percent' are both 0 (a sip would restore nothing)");
        }
        if (durationTicks == MISSING_INT) {
            out.add("'duration_ticks' is missing or not a whole number");
        } else if (durationTicks < 0) {
            out.add("'duration_ticks' must not be negative (is " + durationTicks + ")");
        }
        if (Float.isNaN(instantShare)) {
            out.add("'instant_share' is missing or not a number");
        } else if (instantShare < 0 || instantShare > 1) {
            out.add("'instant_share' must be between 0 and 1 (is " + instantShare + ")");
        } else if (instantShare < 1 && durationTicks == 0) {
            out.add("'instant_share' is below 1 but 'duration_ticks' is 0 (the part over time would have no duration)");
        }
        if (maxCharges != MISSING_INT && chargesPerUse != MISSING_INT && chargesPerUse > maxCharges) {
            out.add("'charges_per_use' (" + chargesPerUse + ") is greater than 'max_charges' (" + maxCharges + ")");
        }
        if (model.equals(MISSING_ID)) {
            out.add("'model' is missing or not an id");
        }
        return out;
    }

    /**
     * Problems that do not make the definition invalid (one WARN line each when the server starts): an unknown
     * {@code rarity} name (the rarity by tier is used then).
     */
    public List<String> warnings() {
        List<String> out = new ArrayList<>();
        if (!rarityName.isEmpty() && namedRarity() == null) {
            out.add("unknown 'rarity' '" + rarityName + "', the rarity by tier is used ("
                    + rarityByTier(tier).getSerializedName() + "; known: "
                    + java.util.Arrays.stream(Rarity.values()).map(Rarity::getSerializedName).toList() + ")");
        }
        return out;
    }

    /**
     * The item rarity of flasks of this definition (component {@code minecraft:rarity}, the color of the name): the
     * {@code rarity} field if it names a known rarity, otherwise by tier: 1 common, 2 uncommon, 3 rare, 4 and up epic.
     */
    public Rarity rarity() {
        Rarity named = namedRarity();
        return named != null ? named : rarityByTier(tier);
    }

    /** The rarity the {@code rarity} field names (case ignored), or null if it is empty or not known. */
    @Nullable
    private Rarity namedRarity() {
        if (rarityName.isEmpty()) {
            return null;
        }
        String name = rarityName.toLowerCase(Locale.ROOT);
        for (Rarity rarity : Rarity.values()) {
            // values() includes rarities other mods add with NeoForge's enum extension
            if (rarity.getSerializedName().equals(name)) {
                return rarity;
            }
        }
        return null;
    }

    /** 1 common, 2 uncommon, 3 rare, 4 and up epic; a missing or invalid tier counts as common. */
    public static Rarity rarityByTier(int tier) {
        if (tier >= 4) {
            return Rarity.EPIC;
        }
        return switch (tier) {
            case 3 -> Rarity.RARE;
            case 2 -> Rarity.UNCOMMON;
            default -> Rarity.COMMON;
        };
    }

    public boolean isValid() {
        return problems().isEmpty();
    }

    /** All at once (instant_share 1): the "vial" variant. Sorts after the variants over time. */
    public boolean isInstant() {
        return instantShare >= 1;
    }

    private static void positive(List<String> out, String field, int value) {
        if (value == MISSING_INT) {
            out.add("'" + field + "' is missing or not a whole number");
        } else if (value <= 0) {
            out.add("'" + field + "' must be greater than 0 (is " + value + ")");
        }
    }
}
