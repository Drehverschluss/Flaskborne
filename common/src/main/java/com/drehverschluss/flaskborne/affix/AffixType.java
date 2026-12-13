package com.drehverschluss.flaskborne.affix;

import com.mojang.serialization.MapCodec;
import java.util.List;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

/**
 * One affix type of the code ({@code "type": "flaskborne:amount"} in an affix file). The types are fixed; a pack builds
 * its own affixes from them with data only (concept 9.9). What a type does when drinking and recharging comes in
 * phases 10 and 11; here a type knows its slot, its parameters, the range its value may have and the arguments of its
 * tooltip text.
 *
 * @param id         type id
 * @param slot       the slot affixes of this type sit in (a file with the other slot is invalid)
 * @param params     codec of the type's own fields in the affix file (read from the same JSON object)
 * @param valueRange allowed range of {@code min}/{@code max}, or null for a type without a value
 * @param check      problems of the parameters beyond what the codec checks (empty = fine)
 * @param args       arguments of the tooltip text ({@code affix.<ns>.<id>.desc})
 * @param descKey    the type's own text, used when an affix has no {@code .desc} key of its own
 *                   ({@code affix_type.<ns>.<path>.desc[.<variant>]})
 * @param <P>        the parameter record
 */
public record AffixType<P>(ResourceLocation id, AffixSlot slot, MapCodec<P> params, @Nullable ValueRange valueRange,
                           Check<P> check, Args<P> args, DescKey<P> descKey) {
    /** Allowed range of a type's value as written in the file. */
    public record ValueRange(double min, double max) {}

    @FunctionalInterface
    public interface Check<P> {
        List<String> problems(P params);
    }

    @FunctionalInterface
    public interface Args<P> {
        /**
         * The arguments of the text.
         *
         * @param valueText  the value as shown ("14", or the range "10–20" on a template that is not rolled yet); null
         *                   for a type without a value
         * @param registries for names that need a registry (effects of a tag); may be null
         */
        Object[] args(P params, @Nullable Object valueText, @Nullable HolderLookup.Provider registries);
    }

    @FunctionalInterface
    public interface DescKey<P> {
        String key(P params);
    }

    public boolean hasValue() {
        return valueRange != null;
    }

    /** Base of the type's own text keys: {@code affix_type.<ns>.<path>}. */
    public String translationBase() {
        return "affix_type." + id.getNamespace() + "." + id.getPath();
    }

    @SuppressWarnings("unchecked")
    public List<String> problemsOf(Object params) {
        return check.problems((P) params);
    }

    @SuppressWarnings("unchecked")
    public Object[] argsOf(Object params, @Nullable Object valueText, @Nullable HolderLookup.Provider registries) {
        return args.args((P) params, valueText, registries);
    }

    @SuppressWarnings("unchecked")
    public String descKeyOf(Object params) {
        return descKey.key((P) params);
    }
}
