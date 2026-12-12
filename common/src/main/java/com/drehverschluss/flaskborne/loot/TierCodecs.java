package com.drehverschluss.flaskborne.loot;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.util.ExtraCodecs;

/** Codecs for maps keyed by flask tier ({@code {"2": 1, "3": 3}}: JSON object keys are always strings). */
public final class TierCodecs {
    /** A tier as a JSON object key: a whole number from 1 up. */
    public static final Codec<Integer> TIER_KEY = Codec.STRING.comapFlatMap(TierCodecs::parseTier, String::valueOf);

    private TierCodecs() {}

    /** Tier -> a value of {@code valueCodec}, sorted by tier. */
    public static <V> Codec<Map<Integer, V>> tierMap(Codec<V> valueCodec) {
        return Codec.unboundedMap(TIER_KEY, valueCodec).xmap(TreeMap::new, m -> m);
    }

    /** Tier -> a number of 0 or more. */
    public static final Codec<Map<Integer, Integer>> TIER_COUNTS = tierMap(ExtraCodecs.NON_NEGATIVE_INT);

    private static DataResult<Integer> parseTier(String key) {
        try {
            int tier = Integer.parseInt(key.trim());
            return tier >= 1 ? DataResult.success(tier) : DataResult.error(() -> "Tier must be 1 or more: " + key);
        } catch (NumberFormatException e) {
            return DataResult.error(() -> "Tier is not a whole number: '" + key + "'");
        }
    }
}
