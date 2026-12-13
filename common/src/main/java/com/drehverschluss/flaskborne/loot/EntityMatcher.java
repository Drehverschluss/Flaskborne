package com.drehverschluss.flaskborne.loot;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;

/**
 * A list of entity type ids and tags as in a mob drop rule: {@code ["minecraft:warden", "#flaskborne:drops/tier_4"]}.
 * Ids of mods that are not installed are kept and simply never match (no error, a pack can list mods it may not have).
 */
public record EntityMatcher(Set<ResourceLocation> ids, List<TagKey<EntityType<?>>> tags) {
    public static final EntityMatcher EMPTY = new EntityMatcher(Set.of(), List.of());

    /** How exact a match is: by id. */
    public static final int BY_ID = 2;
    /** How exact a match is: by tag. */
    public static final int BY_TAG = 1;

    public static final Codec<EntityMatcher> CODEC = Codec.STRING.listOf().comapFlatMap(EntityMatcher::parse, EntityMatcher::write);

    /** Only tags ({@code require}): every entry must start with {@code #}. */
    public static final Codec<List<TagKey<EntityType<?>>>> TAGS_CODEC = Codec.STRING.listOf().comapFlatMap(list -> {
        List<String> notTags = list.stream().filter(s -> !s.startsWith("#")).toList();
        if (!notTags.isEmpty()) {
            return DataResult.error(() -> "'require' takes tags only (#namespace:path), not " + notTags);
        }
        return parse(list).map(EntityMatcher::tags);
    }, tags -> tags.stream().map(t -> "#" + t.location()).toList());

    private static DataResult<EntityMatcher> parse(List<String> entries) {
        Set<ResourceLocation> ids = new LinkedHashSet<>();
        List<TagKey<EntityType<?>>> tags = new ArrayList<>();
        for (String entry : entries) {
            boolean tag = entry.startsWith("#");
            DataResult<ResourceLocation> id = ResourceLocation.read(tag ? entry.substring(1) : entry);
            if (id.error().isPresent()) {
                return DataResult.error(() -> "not an entity id or tag: '" + entry + "'");
            }
            if (tag) {
                tags.add(TagKey.create(Registries.ENTITY_TYPE, id.getOrThrow()));
            } else {
                ids.add(id.getOrThrow());
            }
        }
        return DataResult.success(new EntityMatcher(Set.copyOf(ids), List.copyOf(tags)));
    }

    private List<String> write() {
        List<String> out = new ArrayList<>();
        ids.forEach(id -> out.add(id.toString()));
        tags.forEach(t -> out.add("#" + t.location()));
        return out;
    }

    public boolean isEmpty() {
        return ids.isEmpty() && tags.isEmpty();
    }

    /** {@link #BY_ID} if the id is listed, else {@link #BY_TAG} if a tag holds the type, else 0. */
    public int match(EntityType<?> type, ResourceLocation id) {
        if (ids.contains(id)) {
            return BY_ID;
        }
        for (TagKey<EntityType<?>> tag : tags) {
            if (type.is(tag)) {
                return BY_TAG;
            }
        }
        return 0;
    }
}
