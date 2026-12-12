package com.drehverschluss.flaskborne.flask;

import com.drehverschluss.flaskborne.platform.Services;
import java.util.List;
import java.util.function.BiConsumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.HolderLookup;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/**
 * The one flask item {@code flaskborne:flask}. Everything it is comes from its definition (component
 * {@code flaskborne:flask}). A sip is drunk from the flask slots by key (drink/FlaskDrinking), not by using the item.
 */
public class FlaskItem extends Item {
    private static final String BASE_KEY = "item.flaskborne.flask";
    private static final String UNKNOWN_KEY = "item.flaskborne.flask.unknown";
    /** Extra tooltip lines of the client (key of the slot the flask is in); nothing on a dedicated server. */
    private static BiConsumer<ItemStack, List<Component>> tooltipHook = (stack, lines) -> {};

    public FlaskItem(Properties properties) {
        super(properties);
    }

    /** Set by the client entry point. */
    public static void setTooltipHook(BiConsumer<ItemStack, List<Component>> hook) {
        tooltipHook = hook;
    }

    /** Translation key of a definition's name: {@code flask.<namespace>.<id>} (packs can add their own). */
    public static String nameKey(ResourceKey<FlaskDefinition> key) {
        return "flask." + key.location().getNamespace() + "." + key.location().getPath();
    }

    @Override
    public Component getName(ItemStack stack) {
        ResourceKey<FlaskDefinition> key = Flasks.key(stack);
        if (key == null || Flasks.validDefinition(Services.PLATFORM.currentRegistries(), stack) == null) {
            return Component.translatable(UNKNOWN_KEY);
        }
        String nameKey = nameKey(key);
        Language language = Language.getInstance();
        if (language.has(BASE_KEY)) {
            // our language files are loaded (client, or the integrated server in the same game): pick here
            return Component.translatable(language.has(nameKey) ? nameKey : BASE_KEY);
        }
        // dedicated server (vanilla English only): let the client pick, with a plain fallback
        return Component.translatableWithFallback(nameKey, "Flask");
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        HolderLookup.Provider registries = context.registries();
        if (registries == null) {
            registries = Services.PLATFORM.currentRegistries();
        }
        ResourceKey<FlaskDefinition> key = Flasks.key(stack);
        FlaskDefinition def = Flasks.validDefinition(registries, stack);
        if (key == null) {
            lines.add(Component.translatable("tooltip.flaskborne.no_definition").withStyle(ChatFormatting.GRAY));
            return;
        }
        if (def == null) {
            lines.add(Component.translatable("tooltip.flaskborne.unknown", key.location().toString())
                    .withStyle(ChatFormatting.GRAY));
            return;
        }
        int quality = Flasks.quality(stack);
        lines.add(effectLine(def, quality).withStyle(ChatFormatting.BLUE));
        lines.add(Component.translatable("tooltip.flaskborne.charges", Flasks.charges(stack, def),
                Flasks.maxCharges(def, quality), def.chargesPerUse()).withStyle(ChatFormatting.GRAY));
        if (quality > 0) {
            lines.add(Component.translatable("tooltip.flaskborne.quality", quality).withStyle(ChatFormatting.GRAY));
        }
        lines.add(Component.translatable("tooltip.flaskborne.tier", def.tier()).withStyle(ChatFormatting.GRAY));
        Language language = Language.getInstance();
        if (language.has(BASE_KEY) && !language.has(nameKey(key))) {
            // no name for this definition: show which one it is
            lines.add(Component.translatable("tooltip.flaskborne.id", key.location().toString())
                    .withStyle(ChatFormatting.DARK_GRAY));
        }
        tooltipHook.accept(stack, lines);
    }

    /** "Restores 8 Life over 3 s", "Restores 6 Life instantly" or both parts in one line. */
    public static MutableComponent effectLine(FlaskDefinition def, int quality) {
        float total = Flasks.amount(def, quality);
        FlaskEffect effect = FlaskEffects.get(def.effect());
        Component name = effect != null ? effect.displayName() : Component.literal(def.effect().toString());
        float share = def.instantShare();
        String seconds = format(def.durationTicks() / 20f);
        if (share >= 1) {
            return Component.translatable("tooltip.flaskborne.restore.instant", format(total), name);
        }
        if (share <= 0) {
            return Component.translatable("tooltip.flaskborne.restore.over_time", format(total), name, seconds);
        }
        return Component.translatable("tooltip.flaskborne.restore.mixed", format(total * share),
                format(total * (1 - share)), name, seconds);
    }

    /**
     * Whole numbers without ".0", otherwise one decimal; the decimal separator comes from the language file
     * ({@code flaskborne.format.decimal_separator}, "," in German).
     */
    public static String format(float value) {
        long tenths = Math.round(value * 10.0);
        if (tenths % 10 == 0) {
            return Long.toString(tenths / 10);
        }
        String separator = Language.getInstance().getOrDefault("flaskborne.format.decimal_separator", ".");
        String sign = tenths < 0 ? "-" : "";
        long abs = Math.abs(tenths);
        return sign + (abs / 10) + separator + (abs % 10);
    }
}
