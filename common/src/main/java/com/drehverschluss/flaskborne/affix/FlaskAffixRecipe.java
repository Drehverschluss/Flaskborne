package com.drehverschluss.flaskborne.affix;

import com.drehverschluss.flaskborne.affix.AffixComponents.Entry;
import com.drehverschluss.flaskborne.affix.AffixComponents.PendingAffix;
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
 * Recipe type {@code flaskborne:flask_affix} (concept 9.5, 10): template + flask + addition (a Flask Shard by default) in the
 * smithing table give the flask with a new affix in the slot of the template. It replaces the affix there; the other affix,
 * quality, charges (cut to a lower maximum, never filled up) and all other components stay.
 *
 * <p>The recipe never rolls and draws no random numbers, neither for the preview nor for the result:
 * <ul>
 *   <li>a random template ({@code flaskborne:affix_slot}) or a fixed affix without a roll: a copy of the flask with the mark
 *       {@code flaskborne:pending_affix}; affix and value are drawn when a player takes it out ({@link AffixRolls}). The old affix
 *       stays until then, so a flask with more maximum charges does not lose charges for nothing,</li>
 *   <li>a fixed affix with its roll (templates found in 0.2.0, commands, packs): exactly that affix.</li>
 * </ul>
 *
 * <p>No result (vanilla then shows its red arrow, concept 9.1) for a template without any data (one held on the cursor), an
 * affix that is gone or invalid, a flask without a valid definition, an affix that does not fit the flask
 * ({@link Affixes#whyNot}), a random template when no drawable affix of its kind fits, a flask whose roll is still open, and
 * when exactly the same affix with the same roll is already on the flask. A fixed affix with weight 0 still works. The
 * quality recipe ({@code flaskborne:flask_quality}) needs an empty template slot, so the two never match at the same time.
 *
 * <pre>{"type": "flaskborne:flask_affix", "template": {"item": "flaskborne:affix_template"},
 *  "base": {"item": "flaskborne:flask"}, "addition": {"item": "flaskborne:flask_shard"}}</pre>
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
     * addition slot); null = the default, the Flask Shard. Set when the client gets the recipes.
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
     * The result of the smithing table, or empty if the template can not be put onto the flask (see the class comment). Only
     * looks at the components; the ingredients of the recipe are checked by the caller.
     */
    public static ItemStack apply(@Nullable HolderLookup.Provider registries, ItemStack template, ItemStack flask) {
        FlaskDefinition def = Flasks.validDefinition(registries, flask);
        if (def == null || flask.has(AffixComponents.PENDING_AFFIX)) {
            return ItemStack.EMPTY;
        }
        ResourceKey<AffixDefinition> key = template.get(AffixComponents.AFFIX);
        if (key == null) {
            AffixSlot random = AffixTemplates.randomSlot(template);
            return random != null && AffixRolls.canRoll(registries, random, def)
                    ? pending(flask, new PendingAffix(random, Optional.empty())) : ItemStack.EMPTY;
        }
        AffixDefinition affix = Affixes.lookup(registries, key).orElse(null);
        if (affix == null || Affixes.whyNot(key, affix, def) != null) {
            return ItemStack.EMPTY;
        }
        AffixSlot slot = affix.slot();
        Float roll = template.get(AffixComponents.AFFIX_ROLL);
        if (roll == null) {
            return pending(flask, new PendingAffix(slot, Optional.of(key)));
        }
        Entry entry = new Entry(key, roll);
        if (Affixes.of(flask).get(slot).filter(entry::equals).isPresent()) {
            return ItemStack.EMPTY;
        }
        return withAffix(registries, flask, slot, entry);
    }

    /** One flask like this with the mark "roll still open"; everything else stays, the old affix too. */
    private static ItemStack pending(ItemStack flask, PendingAffix pending) {
        ItemStack out = flask.copyWithCount(1);
        out.set(AffixComponents.PENDING_AFFIX, pending);
        return out;
    }

    /** One flask like this with the affix; charges stay, cut to a lower maximum (P4), never filled up (also for JEI). */
    public static ItemStack withAffix(HolderLookup.Provider registries, ItemStack flask, AffixSlot slot, Entry entry) {
        ItemStack out = flask.copyWithCount(1);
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

    /** Depends on template and flask: a flask stands in (JEI gets one example per kind of template). */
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
