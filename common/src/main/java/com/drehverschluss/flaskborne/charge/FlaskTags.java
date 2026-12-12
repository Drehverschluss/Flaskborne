package com.drehverschluss.flaskborne.charge;

import com.drehverschluss.flaskborne.Constants;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;

/**
 * Entity type tags of Flaskborne (shipped in {@code data/flaskborne/tags/entity_type/}, packs add or remove entries):
 * <ul>
 *   <li>{@code flaskborne:bosses} - more charges on death, charges for hits; starts with {@code #c:bosses}</li>
 *   <li>{@code flaskborne:minibosses} - more charges on death (a type in both tags counts as a boss)</li>
 *   <li>{@code flaskborne:grants_charges} - counts as a victim although it is no monster (empty)</li>
 *   <li>{@code flaskborne:no_charges} - never gives charges, not even as a boss (empty)</li>
 *   <li>{@code flaskborne:animals} - counts as an animal although it is no {@code Animal}, e.g. animals of mods (empty)</li>
 * </ul>
 */
public final class FlaskTags {
    public static final TagKey<EntityType<?>> BOSSES = tag("bosses");
    public static final TagKey<EntityType<?>> MINIBOSSES = tag("minibosses");
    public static final TagKey<EntityType<?>> GRANTS_CHARGES = tag("grants_charges");
    public static final TagKey<EntityType<?>> NO_CHARGES = tag("no_charges");
    public static final TagKey<EntityType<?>> ANIMALS = tag("animals");

    private FlaskTags() {}

    private static TagKey<EntityType<?>> tag(String path) {
        return TagKey.create(Registries.ENTITY_TYPE, Constants.id(path));
    }
}
