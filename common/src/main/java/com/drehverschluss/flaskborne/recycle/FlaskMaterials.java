package com.drehverschluss.flaskborne.recycle;

import java.util.function.Supplier;
import net.minecraft.world.item.Item;

/**
 * The three recycling items (concept 5.1): {@code flaskborne:flask_shard} (from breaking down a flask),
 * {@code flaskborne:unfired_bead} (9 shards) and {@code flaskborne:tempered_bead} (smelted, raises the quality in the
 * smithing table). Created and registered by the loader module, which hands them over here.
 */
public final class FlaskMaterials {
    private static Supplier<? extends Item> shard = FlaskMaterials::missing;
    private static Supplier<? extends Item> unfiredBead = FlaskMaterials::missing;
    private static Supplier<? extends Item> temperedBead = FlaskMaterials::missing;

    private FlaskMaterials() {}

    /** Set by the loader module when it registers the items. */
    public static void set(Supplier<? extends Item> flaskShard, Supplier<? extends Item> unfired,
                           Supplier<? extends Item> tempered) {
        shard = flaskShard;
        unfiredBead = unfired;
        temperedBead = tempered;
    }

    public static Item shard() {
        return shard.get();
    }

    public static Item unfiredBead() {
        return unfiredBead.get();
    }

    public static Item temperedBead() {
        return temperedBead.get();
    }

    private static Item missing() {
        throw new IllegalStateException("Flaskborne material items not registered yet");
    }
}
