package com.drehverschluss.flaskborne.loot;

import com.drehverschluss.flaskborne.flask.FlaskComponents;
import com.drehverschluss.flaskborne.flask.FlaskDefinition;
import com.drehverschluss.flaskborne.flask.Flasks;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * Which flask a drop or a chest gets: one of the valid definitions of a tier, all equally likely. Read from the
 * registry at the moment of the roll, so definitions of packs count and the mana definitions are only there with
 * RunelessRPG. The same rule for boss drops ({@code flaskborne:random_flask}) and chests.
 */
public final class FlaskLoot {
    private FlaskLoot() {}

    /** All valid definitions of {@code tier}, sorted by id (the same random number always picks the same one). */
    public static List<ResourceKey<FlaskDefinition>> definitionsOfTier(@Nullable HolderLookup.Provider registries, int tier) {
        if (registries == null) {
            return List.of();
        }
        return registries.lookup(FlaskComponents.REGISTRY)
                .map(r -> r.listElements()
                        .filter(h -> h.value().isValid() && h.value().tier() == tier)
                        .map(Holder.Reference::key)
                        .sorted(Comparator.comparing(k -> k.location().toString()))
                        .toList())
                .orElse(List.of());
    }

    /** A new full flask of a random valid definition of {@code tier}; empty if the tier has none. */
    public static ItemStack randomFlask(@Nullable HolderLookup.Provider registries, int tier, RandomSource random) {
        List<ResourceKey<FlaskDefinition>> keys = definitionsOfTier(registries, tier);
        if (keys.isEmpty()) {
            return ItemStack.EMPTY;
        }
        return Flasks.create(registries, keys.get(random.nextInt(keys.size())));
    }
}
