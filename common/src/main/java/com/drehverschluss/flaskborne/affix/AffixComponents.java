package com.drehverschluss.flaskborne.affix;

import com.drehverschluss.flaskborne.Constants;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.Optional;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;

/**
 * The affix registry key and the data components of templates and flasks (concept 9.2). Created here with vanilla code
 * only; the loader registers them. All are persistent and synced with immutable values.
 */
public final class AffixComponents {
    /** Datapack registry {@code flaskborne:affix}: files in {@code data/<namespace>/flaskborne/affix/<id>.json}. */
    public static final ResourceKey<Registry<AffixDefinition>> REGISTRY = ResourceKey.createRegistryKey(Constants.id("affix"));

    /** A roll between 0 and 1; values outside are kept at the edge when read. */
    public static final Codec<Float> ROLL_CODEC = Codec.FLOAT.xmap(AffixComponents::clampRoll, AffixComponents::clampRoll);

    /** One affix on a flask: which one and its roll (taken over from the template). */
    public record Entry(ResourceKey<AffixDefinition> affix, float roll) {
        public static final Codec<Entry> CODEC = RecordCodecBuilder.create(i -> i.group(
                ResourceKey.codec(REGISTRY).fieldOf("affix").forGetter(Entry::affix),
                ROLL_CODEC.fieldOf("roll").forGetter(Entry::roll)
        ).apply(i, Entry::new));
        public static final StreamCodec<ByteBuf, Entry> STREAM_CODEC = StreamCodec.composite(
                ResourceKey.streamCodec(REGISTRY), Entry::affix,
                ByteBufCodecs.FLOAT, Entry::roll,
                Entry::new);

        public Entry {
            roll = clampRoll(roll);
        }
    }

    /** The affixes of a flask: at most one prefix and one suffix. */
    public record FlaskAffixes(Optional<Entry> prefix, Optional<Entry> suffix) {
        public static final FlaskAffixes NONE = new FlaskAffixes(Optional.empty(), Optional.empty());
        public static final Codec<FlaskAffixes> CODEC = RecordCodecBuilder.create(i -> i.group(
                Entry.CODEC.optionalFieldOf("prefix").forGetter(FlaskAffixes::prefix),
                Entry.CODEC.optionalFieldOf("suffix").forGetter(FlaskAffixes::suffix)
        ).apply(i, FlaskAffixes::new));
        public static final StreamCodec<ByteBuf, FlaskAffixes> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.optional(Entry.STREAM_CODEC), FlaskAffixes::prefix,
                ByteBufCodecs.optional(Entry.STREAM_CODEC), FlaskAffixes::suffix,
                FlaskAffixes::new);

        public Optional<Entry> get(AffixSlot slot) {
            return slot == AffixSlot.PREFIX ? prefix : suffix;
        }

        public FlaskAffixes with(AffixSlot slot, Optional<Entry> entry) {
            return slot == AffixSlot.PREFIX ? new FlaskAffixes(entry, suffix) : new FlaskAffixes(prefix, entry);
        }

        public boolean isEmpty() {
            return prefix.isEmpty() && suffix.isEmpty();
        }
    }

    /** {@code flaskborne:affix} on a template: which affix it carries. May point to an affix that is gone. */
    public static final DataComponentType<ResourceKey<AffixDefinition>> AFFIX =
            DataComponentType.<ResourceKey<AffixDefinition>>builder()
                    .persistent(ResourceKey.codec(REGISTRY))
                    .networkSynchronized(ResourceKey.streamCodec(REGISTRY))
                    .build();

    /** {@code flaskborne:affix_roll} on a template: the roll, 0 to 1. Missing = not rolled yet. */
    public static final DataComponentType<Float> AFFIX_ROLL = DataComponentType.<Float>builder()
            .persistent(ROLL_CODEC)
            .networkSynchronized(ByteBufCodecs.FLOAT)
            .build();

    /** {@code flaskborne:affixes} on a flask: prefix and suffix with their rolls. Missing = no affixes. */
    public static final DataComponentType<FlaskAffixes> AFFIXES = DataComponentType.<FlaskAffixes>builder()
            .persistent(FlaskAffixes.CODEC)
            .networkSynchronized(FlaskAffixes.STREAM_CODEC)
            .build();

    private AffixComponents() {}

    public static float clampRoll(float roll) {
        return Float.isNaN(roll) ? 0F : Mth.clamp(roll, 0F, 1F);
    }
}
