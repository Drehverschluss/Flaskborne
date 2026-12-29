package com.drehverschluss.flaskborne.client;

import com.drehverschluss.flaskborne.Constants;
import com.drehverschluss.flaskborne.affix.AffixColors;
import com.drehverschluss.flaskborne.affix.AffixSlot;
import com.drehverschluss.flaskborne.affix.AffixTemplates;
import com.drehverschluss.flaskborne.affix.ResolvedAffix;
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
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import org.jetbrains.annotations.Nullable;

/**
 * Models and colors of the affix template (concept 9.10), the same pattern as the flasks ({@link FlaskModels}): every
 * {@code assets/<any namespace>/models/item/affix_template/*.json} is loaded as an extra model, and the item model
 * {@code flaskborne:item/affix_template} is wrapped so that it shows the model named in the affix ({@code model}) or the
 * prefix/suffix base model. Layer 1 of the shown model is tinted with the affix color; a model without a tinted layer
 * keeps its own colors. A random template shows the base model and color of its kind. Without a kind or known affix: the
 * prefix base model, not tinted.
 */
public final class AffixTemplateModels {
    private static final String FOLDER = "models/item/affix_template";
    static final ResourceLocation PREFIX_MODEL = Constants.id("item/affix_template/prefix");
    static final ResourceLocation SUFFIX_MODEL = Constants.id("item/affix_template/suffix");
    private static final Set<ResourceLocation> WARNED = ConcurrentHashMap.newKeySet();

    private AffixTemplateModels() {}

    public static void register(IEventBus modBus) {
        modBus.addListener(ModelEvent.RegisterAdditional.class, AffixTemplateModels::registerAdditional);
        modBus.addListener(ModelEvent.ModifyBakingResult.class, AffixTemplateModels::wrap);
        modBus.addListener(RegisterColorHandlersEvent.Item.class, e -> e.register(AffixTemplateModels::color,
                AffixTemplates.item()));
    }

    private static void registerAdditional(ModelEvent.RegisterAdditional event) {
        Set<ResourceLocation> files = Minecraft.getInstance().getResourceManager()
                .listResources(FOLDER, rl -> rl.getPath().endsWith(".json")).keySet();
        for (ResourceLocation file : files) {
            String path = file.getPath().substring("models/".length(), file.getPath().length() - ".json".length());
            event.register(ModelResourceLocation.standalone(ResourceLocation.fromNamespaceAndPath(file.getNamespace(), path)));
        }
        Constants.LOG.debug("Registered {} affix template models", files.size());
    }

    private static void wrap(ModelEvent.ModifyBakingResult event) {
        ModelResourceLocation key = ModelResourceLocation.inventory(Constants.id("affix_template"));
        BakedModel base = event.getModels().get(key);
        if (base == null) {
            Constants.LOG.error("Item model {} is missing, affix templates cannot show their affix's model", key);
            return;
        }
        WARNED.clear();
        event.getModels().put(key, new Wrapped(base));
    }

    /** Tint index 1 = the affix color (alpha 0xFF, needed in 1.21.1); everything else untinted. */
    private static int color(ItemStack stack, int tintIndex) {
        if (tintIndex != 1) {
            return -1;
        }
        AffixSlot random = AffixTemplates.randomSlot(stack);
        if (random != null) {
            return 0xFF000000 | AffixColors.slotColor(random);
        }
        ResolvedAffix affix = AffixTemplates.resolve(ClientRegistries.current(), stack);
        return affix != null && affix.known() ? 0xFF000000 | affix.color() : -1;
    }

    @Nullable
    private static BakedModel forAffix(ItemStack stack, @Nullable ClientLevel level) {
        AffixSlot random = AffixTemplates.randomSlot(stack);
        if (random != null) {
            BakedModel model = Minecraft.getInstance().getModelManager().getModel(
                    ModelResourceLocation.standalone(random == AffixSlot.SUFFIX ? SUFFIX_MODEL : PREFIX_MODEL));
            return model == Minecraft.getInstance().getModelManager().getMissingModel() ? null : model;
        }
        RegistryAccess registries = level != null ? level.registryAccess() : ClientRegistries.current();
        ResolvedAffix affix = AffixTemplates.resolve(registries, stack);
        if (affix == null || !affix.known()) {
            return null;
        }
        ModelManager models = Minecraft.getInstance().getModelManager();
        ResourceLocation id = affix.definition().model()
                .orElse(affix.slot() == AffixSlot.SUFFIX ? SUFFIX_MODEL : PREFIX_MODEL);
        BakedModel model = models.getModel(ModelResourceLocation.standalone(id));
        if (model == models.getMissingModel()) {
            if (WARNED.add(id)) {
                Constants.LOG.warn("Affix {} names the model {}, which was not found (it must be in "
                        + "assets/{}/models/item/affix_template/); using the base model", affix.key().location(), id,
                        id.getNamespace());
            }
            return null;
        }
        return model;
    }

    private static final class Wrapped extends BakedModelWrapper<BakedModel> {
        private final ItemOverrides overrides;

        Wrapped(BakedModel base) {
            super(base);
            this.overrides = new ItemOverrides() {
                @Override
                public BakedModel resolve(BakedModel model, ItemStack stack, @Nullable ClientLevel level,
                                          @Nullable LivingEntity entity, int seed) {
                    BakedModel byAffix = forAffix(stack, level);
                    return byAffix != null ? byAffix
                            : originalModel.getOverrides().resolve(model, stack, level, entity, seed);
                }
            };
        }

        @Override
        public ItemOverrides getOverrides() {
            return overrides;
        }
    }
}
