package com.drehverschluss.flaskborne.affix;

import com.drehverschluss.flaskborne.affix.AffixComponents.Entry;
import com.drehverschluss.flaskborne.flask.FlaskDefinition;
import com.drehverschluss.flaskborne.flask.Flasks;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SmithingRecipe;
import net.minecraft.world.item.crafting.SmithingRecipeInput;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * Recipe type {@code flaskborne:flask_affix} (concept 9.1, 9.5): template + flask + addition (a Tempered Bead by default)
 * in the smithing table give the flask with the template's affix and its roll. The affix takes its own slot and replaces
 * the affix there; the other affix, quality, charges (clamped to a new highest number, never filled up) and all other
 * components stay. No new roll, no random numbers.
 *
 * <p>No result (vanilla then shows its red arrow, concept 9.1) for a template without an affix or without a roll (one
 * held on the cursor, phase 8 report 1.4), an affix that is gone or invalid, a flask without a valid definition, an
 * affix that does not fit the flask ({@link Affixes#whyNot}) and when exactly the same affix with the same roll is
 * already on the flask. An affix with weight 0 still works. The quality recipe ({@code flaskborne:flask_quality}) needs an
 * empty template slot, so the two never match at the same time.
 *
 * <pre>{"type": "flaskborne:flask_affix", "template": {"item": "flaskborne:affix_template"},
 *  "base": {"item": "flaskborne:flask"}, "addition": {"item": "flaskborne:tempered_bead"}}</pre>
 */
public record FlaskAffixRecipe(Ingredient template, Ingredient base, Ingredient addition) implements SmithingRecipe {
    public static final MapCodec<FlaskAffixRecipe> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Ingredient.CODEC_NONEMPTY.fieldOf("template").forGetter(FlaskAffixRecipe::template),
            Ingredient.CODEC_NONEMPTY.fieldOf("base").forGetter(FlaskAffixRecipe::base),
            Ingredient.CODEC_NONEMPTY.fieldOf("addition").forGetter(FlaskAffixRecipe::addition)
    ).apply(i, FlaskAffixRecipe::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, FlaskAffixRecipe> STREAM_CODEC = StreamCodec.composite(
            Ingredient.CONTENTS_STREAM_CODEC, FlaskAffixRecipe::template,
            Ingredient.CONTENTS_STREAM_CODEC, FlaskAffixRecipe::base,
            Ingredient.CONTENTS_STREAM_CODEC, FlaskAffixRecipe::addition,
            FlaskAffixRecipe::new);

    /** The serializer object; the loader registers it as {@code flaskborne:flask_affix}. */
    public static final RecipeSerializer<FlaskAffixRecipe> SERIALIZER = new RecipeSerializer<>() {
        @Override
        public MapCodec<FlaskAffixRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, FlaskAffixRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    };

    /**
     * Name of the addition of the recipe the client knows (template tooltip "Ingredients:" and the hint on the empty
     * addition slot); null = the default, the Tempered Bead. Set when the client gets the recipes.
     */
    @Nullable
    private static volatile Component shownAddition;

    public static void setShownAddition(@Nullable Component name) {
        shownAddition = name;
    }

    @Nullable
    public static Component shownAddition() {
        return shownAddition;
    }

    /**
     * The flask with the template's affix, or empty if the template can not be put onto it (see the class comment). Only
     * looks at the components; the ingredients of the recipe are checked by the caller. Used by the recipe and the JEI
     * examples.
     */
    public static ItemStack apply(@Nullable HolderLookup.Provider registries, ItemStack template, ItemStack flask) {
        ResourceKey<AffixDefinition> key = template.get(AffixComponents.AFFIX);
        Float roll = template.get(AffixComponents.AFFIX_ROLL);
        if (registries == null || key == null || roll == null) {
            return ItemStack.EMPTY;
        }
        AffixDefinition affix = Affixes.lookup(registries, key).orElse(null);
        FlaskDefinition def = Flasks.validDefinition(registries, flask);
        if (affix == null || def == null || Affixes.whyNot(key, affix, def) != null) {
            return ItemStack.EMPTY;
        }
        AffixSlot slot = affix.slot();
        Entry entry = new Entry(key, roll);
        if (Affixes.of(flask).get(slot).filter(entry::equals).isPresent()) {
            return ItemStack.EMPTY;
        }
        ItemStack out = flask.copyWithCount(1);
        // charges stay, clamped to a new highest number (P4), never filled up (phase 10 report 2.2)
        Flasks.changeKeepingCharges(registries, out, s -> Affixes.set(s, slot, Optional.of(entry)));
        return out;
    }

    private boolean ingredientsMatch(SmithingRecipeInput input) {
        return template.test(input.template()) && base.test(input.base()) && addition.test(input.addition());
    }

    @Override
    public boolean matches(SmithingRecipeInput input, Level level) {
        return ingredientsMatch(input) && !apply(level.registryAccess(), input.template(), input.base()).isEmpty();
    }

    @Override
    public ItemStack assemble(SmithingRecipeInput input, HolderLookup.Provider registries) {
        return ingredientsMatch(input) ? apply(registries, input.template(), input.base()) : ItemStack.EMPTY;
    }

    /** Depends on template and flask: a flask stands in (JEI gets one example per affix). */
    @Override
    public ItemStack getResultItem(HolderLookup.Provider registries) {
        return new ItemStack(Flasks.item());
    }

    @Override
    public boolean isTemplateIngredient(ItemStack stack) {
        return template.test(stack);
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
        return template.getItems().length == 0 || base.getItems().length == 0 || addition.getItems().length == 0;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return SERIALIZER;
    }
}
