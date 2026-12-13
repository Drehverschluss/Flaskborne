package com.drehverschluss.flaskborne.charge;

import com.drehverschluss.flaskborne.Constants;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.function.Function;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import org.jetbrains.annotations.Nullable;

/**
 * Value of the data map {@code flaskborne:kill_charges} on entity types (concept 9.7, phase 8 report 4.6): the charges a
 * kill of this type gives instead of the config value for a kill, miniboss or boss. File
 * {@code data/flaskborne/data_maps/entity_type/kill_charges.json} (in any data pack), e.g. {@code {"values": {"renegades:warrior": {"charges": 10}}}}.
 * Server only (not synced). The loader registers the data map and sets the {@link #setLookup lookup}.
 *
 * @param charges charges per kill, 0 to 10000 (0 = this type gives none)
 */
public record KillCharges(int charges) {
    public static final ResourceLocation ID = Constants.id("kill_charges");
    public static final Codec<KillCharges> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.intRange(0, 10000).fieldOf("charges").forGetter(KillCharges::charges)
    ).apply(i, KillCharges::new));

    private static Function<EntityType<?>, KillCharges> lookup = type -> null;

    /** Set by the loader: the value of the data map for a type (null = not in the map). */
    public static void setLookup(Function<EntityType<?>, KillCharges> getter) {
        lookup = getter;
    }

    /** Charges per kill of this type from the data map, or null if the type is not in it. */
    @Nullable
    public static Integer of(EntityType<?> type) {
        KillCharges value = lookup.apply(type);
        return value == null ? null : value.charges();
    }
}
