package com.drehverschluss.flaskborne.client;

import com.drehverschluss.flaskborne.Constants;
import com.drehverschluss.flaskborne.flask.FlaskDefinition;
import com.drehverschluss.flaskborne.flask.Flasks;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelManager;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import org.jetbrains.annotations.Nullable;

/**
 * Wraps the item model of {@code flaskborne:flask}: the overrides look up the stack's definition and return the model
 * it names. Unknown or invalid definition: the base model. Definition with a model that was not loaded: the base model
 * and one WARN line per model.
 */
final class FlaskBakedModel extends BakedModelWrapper<BakedModel> {
    static final Set<ResourceLocation> WARNED = ConcurrentHashMap.newKeySet();
    private final ItemOverrides overrides;

    FlaskBakedModel(BakedModel base) {
        super(base);
        this.overrides = new ItemOverrides() {
            @Override
            public BakedModel resolve(BakedModel model, ItemStack stack, @Nullable ClientLevel level,
                                      @Nullable LivingEntity entity, int seed) {
                BakedModel byDefinition = forDefinition(stack, level);
                return byDefinition != null ? byDefinition
                        : originalModel.getOverrides().resolve(model, stack, level, entity, seed);
            }
        };
    }

    @Nullable
    private static BakedModel forDefinition(ItemStack stack, @Nullable ClientLevel level) {
        RegistryAccess registries = level != null ? level.registryAccess() : ClientRegistries.current();
        FlaskDefinition def = Flasks.validDefinition(registries, stack);
        if (def == null) {
            return null;
        }
        ModelManager models = Minecraft.getInstance().getModelManager();
        BakedModel model = models.getModel(ModelResourceLocation.standalone(def.model()));
        if (model == models.getMissingModel()) {
            if (WARNED.add(def.model())) {
                Constants.LOG.warn("Flask definition {} names the model {}, which was not found "
                        + "(assets/{}/models/{}.json); using the base flask model", Flasks.key(stack).location(),
                        def.model(), def.model().getNamespace(), def.model().getPath());
            }
            return null;
        }
        return model;
    }

    @Override
    public ItemOverrides getOverrides() {
        return overrides;
    }
}
