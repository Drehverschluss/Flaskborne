package com.drehverschluss.flaskborne.affix;

import com.drehverschluss.flaskborne.Constants;
import com.drehverschluss.flaskborne.flask.FlaskItem;
import com.drehverschluss.flaskborne.platform.Services;
import java.util.Comparator;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SmithingTemplateItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * The affix template {@code flaskborne:affix_template} (concept 9.2, 10): one item, what it does is in its components. Random
 * templates come in two kinds, prefix and suffix; which affix they give is drawn after smithing ({@link AffixRolls}).
 * Templates with a fixed affix stay possible. A subclass of vanilla's smithing template, so the smithing table shows
 * "Applies to" / "Ingredients" and the outlines of the empty base and addition slots (flask P-03 from the block atlas, where
 * Curios puts {@code textures/slot/}, and the shard outline). Stack size 16 and rarity uncommon come from the loader
 * ({@code ModifyDefaultComponentsEvent}); the vanilla constructor takes no item properties (phase 8 report 1.1).
 */
public class AffixTemplateItem extends SmithingTemplateItem {
    public static final String BASE_KEY = "item.flaskborne.affix_template";
    /** Outline of the empty base slot: the flask slot icon P-03 (block atlas through Curios). */
    public static final ResourceLocation EMPTY_FLASK_SLOT = Constants.id("slot/empty_flask_slot");
    /** Outline of the empty addition slot: the flask shard. */
    public static final ResourceLocation EMPTY_SHARD_SLOT = Constants.id("item/empty_slot_flask_shard");

    public AffixTemplateItem() {
        super(Component.translatable(BASE_KEY + ".applies_to").withStyle(ChatFormatting.BLUE),
                Component.translatable("item.flaskborne.flask_shard").withStyle(ChatFormatting.BLUE),
                Component.translatable(BASE_KEY + ".upgrade").withStyle(ChatFormatting.GRAY),
                Component.translatable(BASE_KEY + ".base_slot"),
                Component.translatable(BASE_KEY + ".additions_slot"),
                List.of(EMPTY_FLASK_SLOT),
                List.of(EMPTY_SHARD_SLOT));
    }

    /** Only a template without any data ({@code /give}) becomes a prefix or a suffix template here (server only). */
    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slotId, boolean isSelected) {
        super.inventoryTick(stack, level, entity, slotId, isSelected);
        if (!level.isClientSide()) {
            AffixTemplates.ensureKind(level.registryAccess(), stack, level.random);
        }
    }

    /**
     * "Prefix Flask Template", "Suffix Flask Template"; with a fixed affix "Generous Flask Template", "Flask Template of
     * Clean Blood"; plain "Flask Template" without any data or with an affix that is gone or invalid. Our language files are not loaded on a dedicated server: the client picks the text then.
     */
    @Override
    public Component getName(ItemStack stack) {
        Component base = AffixTexts.ownLanguage() ? Component.translatable(BASE_KEY)
                : Component.translatableWithFallback(BASE_KEY, "Flask Template");
        AffixSlot random = AffixTemplates.randomSlot(stack);
        if (random != null) {
            String key = BASE_KEY + ".random." + random.getSerializedName();
            return AffixTexts.ownLanguage() ? Component.translatable(key) : Component.translatableWithFallback(key,
                    random == AffixSlot.PREFIX ? "Prefix Flask Template" : "Suffix Flask Template");
        }
        ResolvedAffix affix = AffixTemplates.resolve(Services.PLATFORM.currentRegistries(), stack);
        if (affix == null || !affix.valid()) {
            return base;
        }
        String format = BASE_KEY + "." + affix.slot().getSerializedName();
        if (AffixTexts.ownLanguage()) {
            return Component.translatable(format, affix.name(), base);
        }
        String fallback = affix.slot() == AffixSlot.PREFIX ? "%s %s" : "%2$s %1$s";
        return Component.translatableWithFallback(format, fallback, affix.name(), base);
    }

    /**
     * Before vanilla's lines. Random template: "Random prefix, rolled after smithing" in the color of its kind and, with Ctrl
     * held, the affixes it can give. Fixed affix: "Prefix"/"Suffix" in the affix color, the effect with value and range, the
     * restrictions of {@code applies_to}, "Value rolled after smithing" without a roll, a red line for an affix that is gone
     * or invalid.
     */
    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        HolderLookup.Provider registries = context.registries();
        if (registries == null) {
            registries = Services.PLATFORM.currentRegistries();
        }
        ResolvedAffix affix = AffixTemplates.resolve(registries, stack);
        AffixSlot random = AffixTemplates.randomSlot(stack);
        if (random != null) {
            appendRandom(random, registries, lines);
        } else if (affix == null) {
            lines.add(Component.translatable("tooltip.flaskborne.affix_template.random").withStyle(ChatFormatting.GRAY));
        } else if (!affix.valid()) {
            lines.add(affix.problemLine());
        } else {
            AffixDefinition def = affix.definition();
            lines.add(Component.translatable("tooltip.flaskborne.affix_template." + affix.slot().getSerializedName())
                    .withColor(affix.color()));
            MutableComponent effect = affix.description(registries).withStyle(ChatFormatting.WHITE);
            Component range = affix.range();
            if (range != null && affix.roll() != null) {
                effect.append(Component.literal(" (").append(range).append(")").withStyle(ChatFormatting.DARK_GRAY));
            }
            lines.add(effect);
            lines.addAll(def.restrictions());
            if (affix.roll() == null) {
                lines.add(Component.translatable("tooltip.flaskborne.affix_template.value_after").withStyle(ChatFormatting.DARK_GRAY));
            }
        }
        // vanilla's lines ("Applies to:", "Ingredients:") without its title (name and first line say it already), and the ingredient named by the recipe the client knows
        // (flaskborne:flask_affix, a pack may change it); vanilla's text is a fixed field
        lines.add(CommonComponents.EMPTY);
        lines.add(Component.translatable("item.minecraft.smithing_template.applies_to").withStyle(ChatFormatting.GRAY));
        lines.add(CommonComponents.space().append(
                Component.translatable(BASE_KEY + ".applies_to").withStyle(ChatFormatting.BLUE)));
        lines.add(Component.translatable("item.minecraft.smithing_template.ingredients").withStyle(ChatFormatting.GRAY));
        lines.add(CommonComponents.space().append(additionName().copy().withStyle(ChatFormatting.BLUE)));
    }

    /**
     * "Random prefix, rolled after smithing"; with Ctrl held one line per affix the kind can give, the most frequent first
     * (weight 0 is left out): "Generous: +10–20% amount recovered". Without Ctrl a hint at the key.
     */
    private static void appendRandom(AffixSlot slot, @Nullable HolderLookup.Provider registries, List<Component> lines) {
        String name = slot.getSerializedName();
        lines.add(Component.translatable("tooltip.flaskborne.affix_template.random." + name).withColor(AffixColors.slotColor(slot)));
        if (!FlaskItem.affixDetailsShown()) {
            lines.add(Component.translatable("tooltip.flaskborne.affix_template.hold_ctrl").withStyle(ChatFormatting.DARK_GRAY));
            return;
        }
        Affixes.drawable(registries, slot).stream()
                .sorted(Comparator.comparingInt((Holder.Reference<AffixDefinition> h) -> -h.value().weight()))
                .map(h -> new ResolvedAffix(slot, h.key(), h.value(), null))
                .forEach(a -> lines.add(Component.translatable("tooltip.flaskborne.affix_template.possible",
                        a.name().copy().withColor(a.color()), a.description(registries)).withStyle(ChatFormatting.GRAY)));
    }

    /** Hint on the empty addition slot of the smithing table: "Add a Flask Shard", or the recipe's own material. */
    @Override
    public Component getAdditionSlotDescription() {
        Component shown = FlaskAffixRecipe.shownAddition();
        return shown == null ? super.getAdditionSlotDescription()
                : Component.translatable(BASE_KEY + ".additions_slot.other", shown);
    }

    /** Name of the addition of the affix recipe (Flask Shard unless a pack changed the recipe). */
    private static Component additionName() {
        Component shown = FlaskAffixRecipe.shownAddition();
        return shown != null ? shown : Component.translatable("item.flaskborne.flask_shard");
    }
}
