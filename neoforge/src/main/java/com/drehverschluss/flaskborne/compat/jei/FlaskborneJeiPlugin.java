package com.drehverschluss.flaskborne.compat.jei;

import com.drehverschluss.flaskborne.Constants;
import com.drehverschluss.flaskborne.affix.AffixComponents;
import com.drehverschluss.flaskborne.affix.AffixDefinition;
import com.drehverschluss.flaskborne.affix.AffixSlot;
import com.drehverschluss.flaskborne.affix.AffixTemplates;
import com.drehverschluss.flaskborne.affix.Affixes;
import com.drehverschluss.flaskborne.affix.FlaskAffixRecipe;
import com.drehverschluss.flaskborne.flask.FlaskComponents;
import com.drehverschluss.flaskborne.flask.FlaskDefinition;
import com.drehverschluss.flaskborne.flask.Flasks;
import com.drehverschluss.flaskborne.recycle.FlaskQualityRecipe;
import com.drehverschluss.flaskborne.recycle.FlaskSalvageRecipe;
import com.drehverschluss.flaskborne.recycle.TemplateSalvageRecipe;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.builder.IIngredientAcceptor;
import mezz.jei.api.gui.ingredient.IRecipeSlotDrawable;
import mezz.jei.api.ingredients.subtypes.ISubtypeInterpreter;
import mezz.jei.api.ingredients.subtypes.UidContext;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.category.extensions.vanilla.smithing.ISmithingCategoryExtension;
import mezz.jei.api.registration.IExtraIngredientRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.registration.ISubtypeRegistration;
import mezz.jei.api.registration.IVanillaCategoryExtensionRegistration;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.item.crafting.SmithingRecipe;
import net.minecraft.world.item.crafting.SmithingRecipeInput;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.crafting.DataComponentIngredient;
import org.jetbrains.annotations.Nullable;

/**
 * JEI (optional; JEI finds this class through the annotation, it never loads without JEI):
 * <ul>
 *   <li>one entry per flask definition (subtype interpreter, otherwise JEI would show only one flask),</li>
 *   <li>breaking down: one crafting example per valid definition that gives shards ({@code flaskborne:flask_salvage}
 *       itself depends on the flask, JEI cannot draw it, so it is hidden and the examples stand in for it), and one for
 *       the templates ({@code flaskborne:template_salvage}, hidden the same way),</li>
 *   <li>the quality recipe in the smithing category with an empty template slot (JEI only shows it with an extension,
 *       phase 1 report 8),</li>
 *   <li>the affix recipe ({@code flaskborne:flask_affix}): one smithing example per kind of random template (prefix, suffix)
 *       through a second extension: every flask, and as the result the shown flask with one possible affix after the other
 *       at the roll {@link #EXAMPLE_ROLL}; the real recipe is hidden (phase 8 report 1.3),</li>
 *   <li>info pages on every flask (where flasks come from, recycling, affixes) and on every template (where templates come
 *       from, how they are used, breaking them down),</li>
 *   <li>one entry per kind of affix template; a template with a fixed affix counts by its affix (the roll is no subtype).</li>
 * </ul>
 * Shards to bead and the furnace are normal recipes that JEI shows by itself.
 */
@JeiPlugin
public class FlaskborneJeiPlugin implements IModPlugin {
    private static final ResourceLocation UID = Constants.id("jei_plugin");
    /** The roll of the results in the affix examples: the middle of the range, easy to recognize. */
    public static final float EXAMPLE_ROLL = 0.5F;

    @Override
    public ResourceLocation getPluginUid() {
        return UID;
    }

    @Override
    public void registerItemSubtypes(ISubtypeRegistration registration) {
        registration.registerSubtypeInterpreter(Flasks.item(), new ISubtypeInterpreter<ItemStack>() {
            @Override
            @Nullable
            public Object getSubtypeData(ItemStack stack, UidContext context) {
                return Flasks.key(stack);
            }

            /** Still required by JEI 19 (deprecated there, used for older saved bookmarks). */
            @Override
            @SuppressWarnings("deprecation")
            public String getLegacyStringSubtypeInfo(ItemStack stack, UidContext context) {
                ResourceKey<FlaskDefinition> key = Flasks.key(stack);
                return key == null ? "" : key.location().toString();
            }
        });
        // templates: one subtype per kind or fixed affix; the roll is not part of it (phase 8 report 1.3)
        registration.registerSubtypeInterpreter(AffixTemplates.item(), new ISubtypeInterpreter<ItemStack>() {
            @Override
            @Nullable
            public Object getSubtypeData(ItemStack stack, UidContext context) {
                return templateSubtype(stack);
            }

            @Override
            @SuppressWarnings("deprecation")
            public String getLegacyStringSubtypeInfo(ItemStack stack, UidContext context) {
                Object subtype = templateSubtype(stack);
                return subtype instanceof ResourceKey<?> key ? key.location().toString() : subtype == null ? "" : subtype.toString();
            }
        });
    }

    /** The fixed affix or the kind of a template, null without any data. */
    @Nullable
    private static Object templateSubtype(ItemStack stack) {
        ResourceKey<AffixDefinition> affix = stack.get(AffixComponents.AFFIX);
        return affix != null ? affix : AffixTemplates.randomSlot(stack);
    }

    /** The two kinds of random templates. */
    @Override
    public void registerExtraIngredients(IExtraIngredientRegistration registration) {
        RegistryAccess registries = registries();
        if (registries != null) {
            registration.addExtraItemStacks(AffixTemplates.allTemplates(registries));
        }
    }

    @Override
    public void registerVanillaCategoryExtensions(IVanillaCategoryExtensionRegistration registration) {
        registration.getSmithingCategory().addExtension(FlaskQualityRecipe.class, new ISmithingCategoryExtension<>() {
            @Override
            public <T extends IIngredientAcceptor<T>> void setTemplate(FlaskQualityRecipe recipe, T acceptor) {
                // stays empty
            }

            @Override
            public <T extends IIngredientAcceptor<T>> void setBase(FlaskQualityRecipe recipe, T acceptor) {
                acceptor.addItemStacks(List.copyOf(examples(recipe).keySet()));
            }

            @Override
            public <T extends IIngredientAcceptor<T>> void setAddition(FlaskQualityRecipe recipe, T acceptor) {
                acceptor.addIngredients(recipe.addition());
            }

            @Override
            public <T extends IIngredientAcceptor<T>> void setOutput(FlaskQualityRecipe recipe, T acceptor) {
                acceptor.addItemStacks(allResults(examples(recipe)));
            }

            @Override
            public void onDisplayedIngredientsUpdate(FlaskQualityRecipe recipe, IRecipeSlotDrawable template, IRecipeSlotDrawable base,
                                                     IRecipeSlotDrawable addition, IRecipeSlotDrawable output, IFocusGroup focuses) {
                linkFlasks(examples(recipe), base, output, focuses);
            }
        });
        registration.getSmithingCategory().addExtension(AffixExample.class, new ISmithingCategoryExtension<>() {
            @Override
            public <T extends IIngredientAcceptor<T>> void setTemplate(AffixExample recipe, T acceptor) {
                acceptor.addItemStack(recipe.template());
            }

            @Override
            public <T extends IIngredientAcceptor<T>> void setBase(AffixExample recipe, T acceptor) {
                acceptor.addItemStacks(List.copyOf(recipe.examples().keySet()));
            }

            @Override
            public <T extends IIngredientAcceptor<T>> void setAddition(AffixExample recipe, T acceptor) {
                acceptor.addIngredients(recipe.addition());
            }

            @Override
            public <T extends IIngredientAcceptor<T>> void setOutput(AffixExample recipe, T acceptor) {
                acceptor.addItemStacks(allResults(recipe.examples()));
            }

            @Override
            public void onDisplayedIngredientsUpdate(AffixExample recipe, IRecipeSlotDrawable template, IRecipeSlotDrawable base,
                                                     IRecipeSlotDrawable addition, IRecipeSlotDrawable output, IFocusGroup focuses) {
                linkFlasks(recipe.examples(), base, output, focuses);
            }
        });
    }

    /**
     * Keeps the flask in the base slot and the result together. JEI cycles every slot on its own, and with a focus it shortens
     * only the list of the slot it looks at, so the two would drift apart. Uses of a flask (and no focus): the result belongs to
     * the shown flask and goes through what can become of it. Recipes for a flask: the base is the flask that is asked for.
     */
    private static void linkFlasks(Map<ItemStack, List<ItemStack>> examples, IRecipeSlotDrawable base, IRecipeSlotDrawable output,
                                   IFocusGroup focuses) {
        boolean resultWanted = focuses.getItemStackFocuses(RecipeIngredientRole.OUTPUT).findAny().isPresent();
        IRecipeSlotDrawable leading = resultWanted ? output : base;
        IRecipeSlotDrawable following = resultWanted ? base : output;
        List<ItemStack> shown = leading.getDisplayedItemStack().map(Flasks::key)
                .flatMap(key -> examples.entrySet().stream().filter(e -> Objects.equals(Flasks.key(e.getKey()), key)).findFirst())
                .map(e -> resultWanted ? List.of(e.getKey()) : e.getValue()).orElse(List.of());
        if (shown.isEmpty()) {
            following.clearDisplayOverrides();
        } else {
            following.createDisplayOverrides().addItemStacks(shown);
        }
    }

    private static List<ItemStack> allResults(Map<ItemStack, List<ItemStack>> examples) {
        return examples.values().stream().flatMap(List::stream).toList();
    }

    /** Every flask the quality recipe works on and its result. */
    private static Map<ItemStack, List<ItemStack>> examples(FlaskQualityRecipe recipe) {
        RegistryAccess registries = registries();
        Map<ItemStack, List<ItemStack>> out = new LinkedHashMap<>();
        if (registries != null) {
            for (ItemStack flask : Flasks.allFlasks(registries)) {
                ItemStack result = recipe.upgrade(flask, registries);
                if (!result.isEmpty()) {
                    out.put(flask, List.of(result));
                }
            }
        }
        return out;
    }

    /**
     * A smithing recipe only JEI sees: one kind of random template of a {@code flaskborne:flask_affix} recipe with every
     * flask it works on and what can become of it (one stack per possible affix). The game never uses it.
     */
    record AffixExample(ItemStack template, Map<ItemStack, List<ItemStack>> examples, Ingredient addition)
            implements SmithingRecipe {
        @Override
        public boolean matches(SmithingRecipeInput input, Level level) {
            return false;
        }

        @Override
        public ItemStack assemble(SmithingRecipeInput input, HolderLookup.Provider registries) {
            return ItemStack.EMPTY;
        }

        @Override
        public ItemStack getResultItem(HolderLookup.Provider registries) {
            return allResults(examples).stream().findFirst().map(ItemStack::copy).orElse(ItemStack.EMPTY);
        }

        @Override
        public boolean isTemplateIngredient(ItemStack stack) {
            return AffixTemplates.isTemplate(stack);
        }

        @Override
        public boolean isBaseIngredient(ItemStack stack) {
            return Flasks.isFlask(stack);
        }

        @Override
        public boolean isAdditionIngredient(ItemStack stack) {
            return addition.test(stack);
        }

        @Override
        public RecipeSerializer<?> getSerializer() {
            return FlaskAffixRecipe.SERIALIZER;
        }
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        RegistryAccess registries = registries();
        RecipeManager recipes = recipeManager();
        if (registries == null || recipes == null) {
            return;
        }
        List<ItemStack> flasks = Flasks.allFlasks(registries);
        List<ItemStack> templates = AffixTemplates.allTemplates(registries);
        registration.addRecipes(RecipeTypes.CRAFTING, salvageExamples(registries, recipes));
        registration.addRecipes(RecipeTypes.CRAFTING, templateSalvageExamples(recipes, templates));
        registration.addRecipes(RecipeTypes.SMITHING, affixExamples(registries, recipes, flasks, templates));
        if (!flasks.isEmpty()) {
            registration.addIngredientInfo(flasks, VanillaTypes.ITEM_STACK,
                    Component.translatable("jei.flaskborne.flask_info.origin"),
                    Component.translatable("jei.flaskborne.flask_info.recycling"),
                    Component.translatable("jei.flaskborne.flask_info.affixes"));
        }
        if (!templates.isEmpty()) {
            registration.addIngredientInfo(templates, VanillaTypes.ITEM_STACK,
                    Component.translatable("jei.flaskborne.template_info.origin"),
                    Component.translatable("jei.flaskborne.template_info.smithing"),
                    Component.translatable("jei.flaskborne.template_info.salvage"));
        }
    }

    /** One shapeless example per salvage recipe and valid definition with shards: the flask -> its shards. */
    private static List<RecipeHolder<CraftingRecipe>> salvageExamples(RegistryAccess registries, RecipeManager recipes) {
        List<RecipeHolder<CraftingRecipe>> out = new ArrayList<>();
        for (RecipeHolder<CraftingRecipe> holder : recipes.getAllRecipesFor(RecipeType.CRAFTING)) {
            if (!(holder.value() instanceof FlaskSalvageRecipe salvage)) {
                continue;
            }
            registries.lookup(FlaskComponents.REGISTRY).ifPresent(defs -> defs.listElements()
                    .filter(h -> h.value().isValid())
                    .sorted(Flasks.ORDER)
                    .forEach(h -> {
                        int shards = salvage.shardsFor(h.value());
                        if (shards <= 0) {
                            return;
                        }
                        Ingredient flask = DataComponentIngredient.of(false, FlaskComponents.FLASK, h.key(), Flasks.item());
                        ResourceLocation id = Constants.id("jei/" + holder.id().getPath() + "/"
                                + h.key().location().getNamespace() + "/" + h.key().location().getPath());
                        out.add(new RecipeHolder<>(id, new ShapelessRecipe("", CraftingBookCategory.MISC,
                                new ItemStack(salvage.result(), shards), NonNullList.of(Ingredient.EMPTY, flask))));
                    }));
        }
        return out;
    }

    /** One shapeless example per template salvage recipe: any template (both kinds cycle) -> its shards. */
    private static List<RecipeHolder<CraftingRecipe>> templateSalvageExamples(RecipeManager recipes, List<ItemStack> templates) {
        List<RecipeHolder<CraftingRecipe>> out = new ArrayList<>();
        Ingredient template = templates.isEmpty() ? Ingredient.of(AffixTemplates.item())
                : Ingredient.of(templates.stream().map(ItemStack::copy));
        for (RecipeHolder<CraftingRecipe> holder : recipes.getAllRecipesFor(RecipeType.CRAFTING)) {
            if (holder.value() instanceof TemplateSalvageRecipe salvage) {
                out.add(new RecipeHolder<>(Constants.id("jei/" + holder.id().getNamespace() + "/" + holder.id().getPath()),
                        new ShapelessRecipe("", CraftingBookCategory.MISC, new ItemStack(salvage.result(), salvage.shards()),
                                NonNullList.of(Ingredient.EMPTY, template))));
            }
        }
        return out;
    }

    /**
     * One smithing example per affix recipe and kind of random template: the flasks it works on (by the recipe's own rules,
     * {@link FlaskAffixRecipe#apply}) and per flask one result for each affix it can get, the most frequent first.
     */
    private static List<RecipeHolder<SmithingRecipe>> affixExamples(RegistryAccess registries, RecipeManager recipes,
                                                                    List<ItemStack> flasks, List<ItemStack> templates) {
        List<RecipeHolder<SmithingRecipe>> out = new ArrayList<>();
        for (RecipeHolder<SmithingRecipe> holder : recipes.getAllRecipesFor(RecipeType.SMITHING)) {
            if (!(holder.value() instanceof FlaskAffixRecipe recipe)) {
                continue;
            }
            for (ItemStack template : templates) {
                AffixSlot slot = AffixTemplates.randomSlot(template);
                if (slot == null || !recipe.template().test(template)) {
                    continue;
                }
                Map<ItemStack, List<ItemStack>> examples = new LinkedHashMap<>();
                for (ItemStack flask : flasks) {
                    FlaskDefinition def = Flasks.validDefinition(registries, flask);
                    if (def == null || !recipe.base().test(flask) || FlaskAffixRecipe.apply(registries, template, flask).isEmpty()) {
                        continue;
                    }
                    examples.put(flask, Affixes.drawableFor(registries, slot, def).stream()
                            .sorted(Comparator.comparingInt((Holder.Reference<AffixDefinition> h) -> -h.value().weight()))
                            .map(h -> FlaskAffixRecipe.withAffix(registries, flask, slot, new AffixComponents.Entry(h.key(), EXAMPLE_ROLL)))
                            .toList());
                }
                if (!examples.isEmpty()) {
                    ResourceLocation id = Constants.id("jei/" + holder.id().getNamespace() + "/" + holder.id().getPath() + "/"
                            + slot.getSerializedName());
                    out.add(new RecipeHolder<>(id, new AffixExample(template, examples, recipe.addition())));
                }
            }
        }
        return out;
    }

    /** Hides the real salvage and affix recipes (JEI would show them empty or wrong); the examples stay. */
    @Override
    public void onRuntimeAvailable(IJeiRuntime runtime) {
        RecipeManager recipes = recipeManager();
        if (recipes == null) {
            return;
        }
        List<RecipeHolder<CraftingRecipe>> salvage = recipes.getAllRecipesFor(RecipeType.CRAFTING).stream()
                .filter(h -> h.value() instanceof FlaskSalvageRecipe || h.value() instanceof TemplateSalvageRecipe)
                .toList();
        if (!salvage.isEmpty()) {
            runtime.getRecipeManager().hideRecipes(RecipeTypes.CRAFTING, salvage);
        }
        List<RecipeHolder<SmithingRecipe>> affix = recipes.getAllRecipesFor(RecipeType.SMITHING).stream()
                .filter(h -> h.value() instanceof FlaskAffixRecipe)
                .toList();
        if (!affix.isEmpty()) {
            runtime.getRecipeManager().hideRecipes(RecipeTypes.SMITHING, affix);
        }
    }

    @Nullable
    private static RegistryAccess registries() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null) {
            return mc.level.registryAccess();
        }
        return mc.getConnection() != null ? mc.getConnection().registryAccess() : null;
    }

    @Nullable
    private static RecipeManager recipeManager() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null) {
            return mc.level.getRecipeManager();
        }
        return mc.getConnection() != null ? mc.getConnection().getRecipeManager() : null;
    }
}
