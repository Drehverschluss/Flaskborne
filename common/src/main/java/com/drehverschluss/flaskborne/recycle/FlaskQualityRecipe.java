package com.drehverschluss.flaskborne.recycle;

import com.drehverschluss.flaskborne.flask.FlaskComponents;
import com.drehverschluss.flaskborne.flask.Flasks;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SmithingRecipe;
import net.minecraft.world.item.crafting.SmithingRecipeInput;
import net.minecraft.world.level.Level;

/**
 * Recipe type {@code flaskborne:flask_quality} (concept 5.1): smithing table with an <b>empty</b> template slot, a flask
 * in the base slot and the addition (a Tempered Bead) raise the flask's quality by {@code quality_step}, up to
 * {@code max_quality}. The rest of the stack stays (definition, charges). At full quality and for an unknown flask there
 * is no result; with the template slot empty vanilla never shows the red arrow (phase 1 report 8). The template slot
 * stays free for later affix templates (own recipe type).
 *
 * <pre>{"type": "flaskborne:flask_quality", "base": {"item": "flaskborne:flask"},
 *  "addition": {"item": "flaskborne:tempered_bead"}, "quality_step": 1, "max_quality": 20}</pre>
 */
public record FlaskQualityRecipe(Ingredient base, Ingredient addition, int qualityStep, int maxQuality)
        implements SmithingRecipe {
    public static final int DEFAULT_STEP = 1;
    public static final int DEFAULT_MAX = 20;

    public static final MapCodec<FlaskQualityRecipe> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Ingredient.CODEC_NONEMPTY.fieldOf("base").forGetter(FlaskQualityRecipe::base),
            Ingredient.CODEC_NONEMPTY.fieldOf("addition").forGetter(FlaskQualityRecipe::addition),
            ExtraCodecs.POSITIVE_INT.optionalFieldOf("quality_step", DEFAULT_STEP).forGetter(FlaskQualityRecipe::qualityStep),
            Codec.intRange(1, Flasks.MAX_QUALITY).optionalFieldOf("max_quality", DEFAULT_MAX).forGetter(FlaskQualityRecipe::maxQuality)
    ).apply(i, FlaskQualityRecipe::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, FlaskQualityRecipe> STREAM_CODEC = StreamCodec.composite(
            Ingredient.CONTENTS_STREAM_CODEC, FlaskQualityRecipe::base,
            Ingredient.CONTENTS_STREAM_CODEC, FlaskQualityRecipe::addition,
            ByteBufCodecs.VAR_INT, FlaskQualityRecipe::qualityStep,
            ByteBufCodecs.VAR_INT, FlaskQualityRecipe::maxQuality,
            FlaskQualityRecipe::new);

    /** The serializer object; the loader registers it as {@code flaskborne:flask_quality}. */
    public static final RecipeSerializer<FlaskQualityRecipe> SERIALIZER = new RecipeSerializer<>() {
        @Override
        public MapCodec<FlaskQualityRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, FlaskQualityRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    };

    /** Step and maximum of the recipe the client knows (Tempered Bead tooltip); set when the client gets the recipes. */
    private static volatile int[] shown = {DEFAULT_STEP, DEFAULT_MAX};

    public static void setShown(int step, int max) {
        shown = new int[] {step, max};
    }

    /** {step, max} for the tooltip of the Tempered Bead. */
    public static Object[] shownArgs() {
        int[] s = shown;
        return new Object[] {s[0], s[1]};
    }

    /** The upgraded copy of {@code flask}, or empty if this recipe does not apply to it. */
    public ItemStack upgrade(ItemStack flask, HolderLookup.Provider registries) {
        if (!base.test(flask) || Flasks.validDefinition(registries, flask) == null) {
            return ItemStack.EMPTY;
        }
        int quality = Flasks.quality(flask);
        if (quality >= maxQuality) {
            return ItemStack.EMPTY;
        }
        ItemStack out = flask.copyWithCount(1);
        out.set(FlaskComponents.QUALITY, Math.min(maxQuality, quality + qualityStep));
        return out;
    }

    @Override
    public boolean matches(SmithingRecipeInput input, Level level) {
        return input.template().isEmpty() && addition.test(input.addition())
                && !upgrade(input.base(), level.registryAccess()).isEmpty();
    }

    @Override
    public ItemStack assemble(SmithingRecipeInput input, HolderLookup.Provider registries) {
        if (!input.template().isEmpty() || !addition.test(input.addition())) {
            return ItemStack.EMPTY;
        }
        return upgrade(input.base(), registries);
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider registries) {
        return new ItemStack(Flasks.item());
    }

    /** Never: the template slot stays empty (and free for later affix templates). */
    @Override
    public boolean isTemplateIngredient(ItemStack stack) {
        return false;
    }

    @Override
    public boolean isBaseIngredient(ItemStack stack) {
        return base.test(stack);
    }

    @Override
    public boolean isAdditionIngredient(ItemStack stack) {
        return addition.test(stack);
    }

    @Override
    public boolean isIncomplete() {
        return base.getItems().length == 0 || addition.getItems().length == 0;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return SERIALIZER;
    }
}
