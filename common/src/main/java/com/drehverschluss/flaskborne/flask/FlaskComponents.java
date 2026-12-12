package com.drehverschluss.flaskborne.flask;

import com.drehverschluss.flaskborne.Constants;
import com.mojang.serialization.Codec;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.ResourceKey;

/**
 * The datapack registry key and the three data components of a flask stack. The component objects are created here
 * (vanilla code only); each loader registers them under the names below. All are persistent and synced to the client
 * with immutable values, so the slots send every change to the client on their own (phase 1).
 */
public final class FlaskComponents {
    /** Datapack registry {@code flaskborne:flask}: files in {@code data/<namespace>/flaskborne/flask/<id>.json}. */
    public static final ResourceKey<Registry<FlaskDefinition>> REGISTRY =
            ResourceKey.createRegistryKey(Constants.id("flask"));

    /** {@code flaskborne:flask}: which definition this flask uses. The key may point to a definition that is gone. */
    public static final DataComponentType<ResourceKey<FlaskDefinition>> FLASK =
            DataComponentType.<ResourceKey<FlaskDefinition>>builder()
                    .persistent(ResourceKey.codec(REGISTRY))
                    .networkSynchronized(ResourceKey.streamCodec(REGISTRY))
                    .build();

    /** {@code flaskborne:charges}: current charges. Missing = full. */
    public static final DataComponentType<Integer> CHARGES = DataComponentType.<Integer>builder()
            .persistent(Codec.INT)
            .networkSynchronized(ByteBufCodecs.VAR_INT)
            .build();

    /** {@code flaskborne:quality}: quality in percent, 0 to {@link Flasks#MAX_QUALITY} (raised in the smithing table up to the recipe's {@code max_quality}). Missing = 0. */
    public static final DataComponentType<Integer> QUALITY = DataComponentType.<Integer>builder()
            .persistent(Codec.INT)
            .networkSynchronized(ByteBufCodecs.VAR_INT)
            .build();

    private FlaskComponents() {}
}
