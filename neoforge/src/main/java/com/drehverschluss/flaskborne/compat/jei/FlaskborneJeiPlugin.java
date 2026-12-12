package com.drehverschluss.flaskborne.compat.jei;

import com.drehverschluss.flaskborne.Constants;
import com.drehverschluss.flaskborne.flask.FlaskDefinition;
import com.drehverschluss.flaskborne.flask.Flasks;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.ingredients.subtypes.ISubtypeInterpreter;
import mezz.jei.api.ingredients.subtypes.UidContext;
import mezz.jei.api.registration.ISubtypeRegistration;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * JEI (optional; JEI finds this class through the annotation, it never loads without JEI). One entry per flask
 * definition: without the subtype interpreter JEI would show only one flask. Recipes come in phase 6.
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
    }
}
