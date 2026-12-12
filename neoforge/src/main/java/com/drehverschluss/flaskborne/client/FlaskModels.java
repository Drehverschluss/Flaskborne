package com.drehverschluss.flaskborne.client;

import com.drehverschluss.flaskborne.Constants;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ModelEvent;

/**
 * Item model per flask definition (Apotheosis gem pattern, phase 1 report 7): every
 * {@code assets/<any namespace>/models/item/flask/*.json} is loaded as an extra model, and the item model
 * {@code flaskborne:item/flask} is wrapped so that it shows the model named in the stack's definition.
 */
public final class FlaskModels {
    private static final String FOLDER = "models/item/flask";

    private FlaskModels() {}

    public static void register(IEventBus modBus) {
        modBus.addListener(ModelEvent.RegisterAdditional.class, FlaskModels::registerAdditional);
        modBus.addListener(ModelEvent.ModifyBakingResult.class, FlaskModels::wrap);
    }

    private static void registerAdditional(ModelEvent.RegisterAdditional event) {
        Set<ResourceLocation> files = Minecraft.getInstance().getResourceManager()
                .listResources(FOLDER, rl -> rl.getPath().endsWith(".json")).keySet();
        for (ResourceLocation file : files) {
            String path = file.getPath().substring("models/".length(), file.getPath().length() - ".json".length());
            event.register(ModelResourceLocation.standalone(ResourceLocation.fromNamespaceAndPath(file.getNamespace(), path)));
        }
        Constants.LOG.debug("Registered {} flask models", files.size());
    }

    private static void wrap(ModelEvent.ModifyBakingResult event) {
        ModelResourceLocation key = ModelResourceLocation.inventory(Constants.id("flask"));
        BakedModel base = event.getModels().get(key);
        if (base == null) {
            Constants.LOG.error("Item model {} is missing, flasks cannot show their definition's model", key);
            return;
        }
        FlaskBakedModel.WARNED.clear();
        event.getModels().put(key, new FlaskBakedModel(base));
    }
}
