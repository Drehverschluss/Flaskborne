package com.drehverschluss.flaskborne.recycle;

import com.drehverschluss.flaskborne.flask.FlaskDefinition;
import com.drehverschluss.flaskborne.flask.Flasks;
import com.drehverschluss.flaskborne.loot.TierCodecs;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * Recipe type {@code flaskborne:flask_salvage} (concept 5.1): one flask alone in the crafting grid breaks down into
 * shards. How many depends only on the tier of its definition ({@code shards_per_tier}); charges and quality do not
 * count. A tier that is not in the map, a count of 0 and an unknown flask (definition missing or invalid) give no
 * result. A pack with its own tiers only adds them to the map.
 *
 * <pre>{"type": "flaskborne:flask_salvage", "result": "flaskborne:flask_shard", "shards_per_tier": {"2": 1, "3": 3, "4": 5}}</pre>
 */
public record FlaskSalvageRecipe(CraftingBookCategory category, Item result, Map<Integer, Integer> shardsPerTier)
        implements CraftingRecipe {
    public static final MapCodec<FlaskSalvageRecipe> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            CraftingBookCategory.CODEC.optionalFieldOf("category", CraftingBookCategory.MISC).forGetter(FlaskSalvageRecipe::category),
            BuiltInRegistries.ITEM.byNameCodec().fieldOf("result").forGetter(FlaskSalvageRecipe::result),
            TierCodecs.TIER_COUNTS.fieldOf("shards_per_tier").forGetter(FlaskSalvageRecipe::shardsPerTier)
    ).apply(i, FlaskSalvageRecipe::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, FlaskSalvageRecipe> STREAM_CODEC = StreamCodec.composite(
            CraftingBookCategory.STREAM_CODEC, FlaskSalvageRecipe::category,
            ByteBufCodecs.registry(Registries.ITEM), FlaskSalvageRecipe::result,
            ByteBufCodecs.map(HashMap::new, ByteBufCodecs.VAR_INT, ByteBufCodecs.VAR_INT), FlaskSalvageRecipe::shardsPerTier,
            FlaskSalvageRecipe::new);

    /** The serializer object; the loader registers it as {@code flaskborne:flask_salvage}. */
    public static final RecipeSerializer<FlaskSalvageRecipe> SERIALIZER = new RecipeSerializer<>() {
        @Override
        public MapCodec<FlaskSalvageRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, FlaskSalvageRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    };

    /** Shards for a flask of this definition (0 = none). */
    public int shardsFor(FlaskDefinition def) {
        return Math.max(0, shardsPerTier.getOrDefault(def.tier(), 0));
    }

    /** The only stack of the grid, or null if there is not exactly one. */
    @Nullable
    private static ItemStack single(CraftingInput input) {
        if (input.ingredientCount() != 1) {
            return null;
        }
        for (ItemStack stack : input.items()) {
            if (!stack.isEmpty()) {
                return stack;
            }
        }
        return null;
    }

    private int shards(CraftingInput input, @Nullable HolderLookup.Provider registries) {
        ItemStack stack = single(input);
        if (stack == null || !Flasks.isFlask(stack)) {
            return 0;
        }
        FlaskDefinition def = Flasks.validDefinition(registries, stack);
        return def == null ? 0 : shardsFor(def);
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return shards(input, level.registryAccess()) > 0;
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        int count = shards(input, registries);
        return count > 0 ? new ItemStack(result, count) : ItemStack.EMPTY;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 1;
    }

    /** Depends on the flask: nothing to show in the recipe book (JEI gets examples per definition). */
    @Override
    public ItemStack getResultItem(HolderLookup.Provider registries) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return SERIALIZER;
    }
}
