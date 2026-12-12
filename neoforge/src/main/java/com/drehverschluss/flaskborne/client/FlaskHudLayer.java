package com.drehverschluss.flaskborne.client;

import com.drehverschluss.flaskborne.Constants;
import com.drehverschluss.flaskborne.config.FlaskborneClientConfig;
import com.drehverschluss.flaskborne.hud.FlaskHud;
import com.drehverschluss.flaskborne.registry.FlaskborneRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffectInstance;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.extensions.common.IClientMobEffectExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

/**
 * The flask HUD on NeoForge: own layer {@code flaskborne:flasks} above {@code minecraft:experience_level} (after the
 * hotbar and the bars, below effects, titles and chat), drawn in a try/catch (an error turns the element off for the game
 * session, {@link FlaskHud#fail}); and the client side of the display effects ({@code effect.showIcon}).
 */
public final class FlaskHudLayer {
    public static final ResourceLocation LAYER = Constants.id("flasks");

    private FlaskHudLayer() {}

    public static void register(IEventBus modBus) {
        modBus.addListener(RegisterGuiLayersEvent.class, e -> {
            e.registerAbove(VanillaGuiLayers.EXPERIENCE_LEVEL, LAYER, (graphics, deltaTracker) -> {
                try {
                    FlaskHud.render(graphics);
                } catch (RuntimeException | LinkageError error) {
                    FlaskHud.fail(error);
                }
            });
            Constants.LOG.info("Flaskborne: registered HUD layer {} above {}", LAYER, VanillaGuiLayers.EXPERIENCE_LEVEL);
        });
        modBus.addListener(RegisterClientExtensionsEvent.class, e -> e.registerMobEffect(new IClientMobEffectExtensions() {
            @Override
            public boolean isVisibleInInventory(MobEffectInstance instance) {
                return FlaskborneClientConfig.showIcon();
            }

            @Override
            public boolean isVisibleInGui(MobEffectInstance instance) {
                return FlaskborneClientConfig.showIcon();
            }
        }, FlaskborneRegistries.LIFE_RECOVERY.get(), FlaskborneRegistries.MANA_RECOVERY.get()));
    }
}
