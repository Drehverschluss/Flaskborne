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

    /** One affix on a flask: which one and its roll. */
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

    /**
     * A roll that is still to come on a flask from the smithing table: which slot gets a new affix and, for a template with
     * a fixed affix, which one. It says nothing about the result (nothing is drawn before the flask is in an inventory).
     */
    public record PendingAffix(AffixSlot slot, Optional<ResourceKey<AffixDefinition>> affix) {
        public static final Codec<PendingAffix> CODEC = RecordCodecBuilder.create(i -> i.group(
                AffixSlot.CODEC.fieldOf("slot").forGetter(PendingAffix::slot),
                ResourceKey.codec(REGISTRY).optionalFieldOf("affix").forGetter(PendingAffix::affix)
        ).apply(i, PendingAffix::new));
        public static final StreamCodec<ByteBuf, PendingAffix> STREAM_CODEC = StreamCodec.composite(
                AffixSlot.STREAM_CODEC, PendingAffix::slot,
                ByteBufCodecs.optional(ResourceKey.streamCodec(REGISTRY)), PendingAffix::affix,
                PendingAffix::new);
    }

    /**
     * {@code flaskborne:affix_slot} on a template: a random template of this kind (prefix or suffix). The affix and its value
     * are drawn after smithing. All random templates of a kind have exactly this one component, so they stack.
     */
    public static final DataComponentType<AffixSlot> AFFIX_SLOT = DataComponentType.<AffixSlot>builder()
            .persistent(AffixSlot.CODEC)
            .networkSynchronized(AffixSlot.STREAM_CODEC)
            .build();

    /** {@code flaskborne:pending_affix} on a flask: smithed, but not rolled yet. Gone after the first inventory tick. */
    public static final DataComponentType<PendingAffix> PENDING_AFFIX = DataComponentType.<PendingAffix>builder()
            .persistent(PendingAffix.CODEC)
            .networkSynchronized(PendingAffix.STREAM_CODEC)
            .build();

    /**
     * {@code flaskborne:affix} on a template: a fixed affix (templates found in 0.2.0, commands, packs). May point to an
     * affix that is gone. Wins over {@link #AFFIX_SLOT}.
     */
    public static final DataComponentType<ResourceKey<AffixDefinition>> AFFIX =
            DataComponentType.<ResourceKey<AffixDefinition>>builder()
                    .persistent(ResourceKey.codec(REGISTRY))
                    .networkSynchronized(ResourceKey.streamCodec(REGISTRY))
                    .build();

    /** {@code flaskborne:affix_roll} on a template with a fixed affix: the roll, 0 to 1. Missing = rolled after smithing. */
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
