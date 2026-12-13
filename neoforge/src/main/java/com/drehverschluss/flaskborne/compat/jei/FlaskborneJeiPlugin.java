package com.drehverschluss.flaskborne.compat.jei;

import com.drehverschluss.flaskborne.Constants;
import com.drehverschluss.flaskborne.affix.AffixDefinition;
import com.drehverschluss.flaskborne.affix.AffixTemplateItem;
import com.drehverschluss.flaskborne.affix.AffixTemplates;
import com.drehverschluss.flaskborne.flask.FlaskComponents;
import com.drehverschluss.flaskborne.flask.FlaskDefinition;
import com.drehverschluss.flaskborne.flask.Flasks;
import com.drehverschluss.flaskborne.recycle.FlaskQualityRecipe;
import com.drehverschluss.flaskborne.recycle.FlaskSalvageRecipe;
import java.util.ArrayList;
import java.util.List;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.builder.IIngredientAcceptor;
import mezz.jei.api.ingredients.subtypes.ISubtypeInterpreter;
import mezz.jei.api.ingredients.subtypes.UidContext;
import mezz.jei.api.recipe.category.extensions.vanilla.smithing.ISmithingCategoryExtension;
import mezz.jei.api.registration.IExtraIngredientRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.registration.ISubtypeRegistration;
import mezz.jei.api.registration.IVanillaCategoryExtensionRegistration;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.client.Minecraft;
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
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.neoforged.neoforge.common.crafting.DataComponentIngredient;
import org.jetbrains.annotations.Nullable;

/**
 * JEI (optional; JEI finds this class through the annotation, it never loads without JEI):
 * <ul>
 *   <li>one entry per flask definition (subtype interpreter, otherwise JEI would show only one flask),</li>
 *   <li>breaking down: one crafting example per valid definition that gives shards ({@code flaskborne:flask_salvage}
 *       itself depends on the flask, JEI cannot draw it, so it is hidden and the examples stand in for it),</li>
 *   <li>the quality recipe in the smithing category with an empty template slot (JEI only shows it with an extension,
 *       phase 1 report 8),</li>
 *   <li>an info page on every flask: where higher tiers come from,</li>
 *   <li>one entry per affix template affix (the roll is no subtype), the drawable affixes as extra entries.</li>
 * </ul>
 * Shards to bead and the furnace are normal recipes that JEI shows by itself.
 */
@JeiPlugin
public class FlaskborneJeiPlugin implements IModPlugin {
    private static final ResourceLocation UID = Constants.id("jei_plugin");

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
        // templates: one subtype per affix; the roll is not part of it (phase 8 report 1.3)
        registration.registerSubtypeInterpreter(AffixTemplates.item(), new ISubtypeInterpreter<ItemStack>() {
            @Override
            @Nullable
            public Object getSubtypeData(ItemStack stack, UidContext context) {
                return AffixTemplateItem.affixKey(stack);
            }

            @Override
            @SuppressWarnings("deprecation")
            public String getLegacyStringSubtypeInfo(ItemStack stack, UidContext context) {
                ResourceKey<AffixDefinition> key = AffixTemplateItem.affixKey(stack);
                return key == null ? "" : key.location().toString();
            }
        });
    }

    /** One template (not rolled) per drawable affix: weight 0 and invalid affixes are left out. */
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
                acceptor.addItemStacks(examples(recipe).bases);
            }

            @Override
            public <T extends IIngredientAcceptor<T>> void setAddition(FlaskQualityRecipe recipe, T acceptor) {
                acceptor.addIngredients(recipe.addition());
            }

            @Override
            public <T extends IIngredientAcceptor<T>> void setOutput(FlaskQualityRecipe recipe, T acceptor) {
                acceptor.addItemStacks(examples(recipe).results);
            }
        });
    }

    /** Bases and results in the same order, so JEI cycles them together. */
    private record Examples(List<ItemStack> bases, List<ItemStack> results) {}

    private static Examples examples(FlaskQualityRecipe recipe) {
        RegistryAccess registries = registries();
        List<ItemStack> bases = new ArrayList<>();
        List<ItemStack> results = new ArrayList<>();
        if (registries != null) {
            for (ItemStack flask : Flasks.allFlasks(registries)) {
                ItemStack result = recipe.upgrade(flask, registries);
                if (!result.isEmpty()) {
                    bases.add(flask);
                    results.add(result);
                }
            }
        }
        return new Examples(bases, results);
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        RegistryAccess registries = registries();
        RecipeManager recipes = recipeManager();
        if (registries == null || recipes == null) {
            return;
        }
        List<ItemStack> flasks = Flasks.allFlasks(registries);
        registration.addRecipes(RecipeTypes.CRAFTING, salvageExamples(registries, recipes));
        if (!flasks.isEmpty()) {
            registration.addIngredientInfo(flasks, VanillaTypes.ITEM_STACK,
                    Component.translatable("jei.flaskborne.flask_info.origin"),
                    Component.translatable("jei.flaskborne.flask_info.recycling"));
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

    /** Hides the real salvage recipes (JEI would show them empty); the examples stay. */
    @Override
    public void onRuntimeAvailable(IJeiRuntime runtime) {
        RecipeManager recipes = recipeManager();
        if (recipes == null) {
            return;
        }
        List<RecipeHolder<CraftingRecipe>> salvage = recipes.getAllRecipesFor(RecipeType.CRAFTING).stream()
                .filter(h -> h.value() instanceof FlaskSalvageRecipe)
                .toList();
        if (!salvage.isEmpty()) {
            runtime.getRecipeManager().hideRecipes(RecipeTypes.CRAFTING, salvage);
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

