package com.drehverschluss.flaskborne.recycle;

import com.drehverschluss.flaskborne.affix.AffixTemplates;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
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

/**
 * Recipe type {@code flaskborne:template_salvage} (concept 9.1, 9.9): one affix template alone in the crafting grid breaks
 * down into {@code shards} of {@code result} (2 Flask Shards by default). Works for every template, rolled or not, also
 * with an affix that is gone or invalid, so no template is ever useless. Special (not in the recipe book), like
 * {@code flaskborne:flask_salvage}.
 *
 * <pre>{"type": "flaskborne:template_salvage", "result": "flaskborne:flask_shard", "shards": 2}</pre>
 */
public record TemplateSalvageRecipe(CraftingBookCategory category, Item result, int shards) implements CraftingRecipe {
    public static final int DEFAULT_SHARDS = 2;

    public static final MapCodec<TemplateSalvageRecipe> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            CraftingBookCategory.CODEC.optionalFieldOf("category", CraftingBookCategory.MISC).forGetter(TemplateSalvageRecipe::category),
            BuiltInRegistries.ITEM.byNameCodec().fieldOf("result").forGetter(TemplateSalvageRecipe::result),
            Codec.intRange(1, 64).optionalFieldOf("shards", DEFAULT_SHARDS).forGetter(TemplateSalvageRecipe::shards)
    ).apply(i, TemplateSalvageRecipe::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, TemplateSalvageRecipe> STREAM_CODEC = StreamCodec.composite(
            CraftingBookCategory.STREAM_CODEC, TemplateSalvageRecipe::category,
            ByteBufCodecs.registry(Registries.ITEM), TemplateSalvageRecipe::result,
            ByteBufCodecs.VAR_INT, TemplateSalvageRecipe::shards,
            TemplateSalvageRecipe::new);

    /** The serializer object; the loader registers it as {@code flaskborne:template_salvage}. */
    public static final RecipeSerializer<TemplateSalvageRecipe> SERIALIZER = new RecipeSerializer<>() {
        @Override
        public MapCodec<TemplateSalvageRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, TemplateSalvageRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    };

    /** Exactly one stack in the grid and it is an affix template. */
    private static boolean onlyTemplate(CraftingInput input) {
        if (input.ingredientCount() != 1) {
            return false;
        }
        for (ItemStack stack : input.items()) {
            if (!stack.isEmpty()) {
                return AffixTemplates.isTemplate(stack);
            }
        }
        return false;
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return onlyTemplate(input);
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        return onlyTemplate(input) ? new ItemStack(result, shards) : ItemStack.EMPTY;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 1;
    }

    /** The shards (JEI builds its example from the template list, the recipe book does not show special recipes). */
    @Override
    public ItemStack getResultItem(HolderLookup.Provider registries) {
        return new ItemStack(result, shards);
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
