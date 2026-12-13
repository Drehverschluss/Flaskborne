package com.drehverschluss.flaskborne.affix;

import com.drehverschluss.flaskborne.Constants;
import com.drehverschluss.flaskborne.platform.Services;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SmithingTemplateItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * The affix template {@code flaskborne:affix_template} (concept 9.2): one item, the affix and its roll are components.
 * A subclass of vanilla's smithing template, so the smithing table shows "Applies to" / "Ingredients" and the outlines of
 * the empty base and addition slots (flask P-03 from the block atlas, where Curios puts {@code textures/slot/}, and the
 * bead outline). Stack size 1 and rarity uncommon come from the loader ({@code ModifyDefaultComponentsEvent}); the
 * vanilla constructor takes no item properties (phase 8 report 1.1).
 *
 * <p>A template without a roll (creative, {@code /give}, quest rewards) rolls in its first inventory tick on the server;
 * without an affix it draws one by weight first. On the cursor and on the ground it does not roll (phase 8 report 1.4).
 */
public class AffixTemplateItem extends SmithingTemplateItem {
    public static final String BASE_KEY = "item.flaskborne.affix_template";
    /** Outline of the empty base slot: the flask slot icon P-03 (block atlas through Curios). */
    public static final ResourceLocation EMPTY_FLASK_SLOT = Constants.id("slot/empty_flask_slot");
    /** Outline of the empty addition slot: the tempered bead. */
    public static final ResourceLocation EMPTY_BEAD_SLOT = Constants.id("item/empty_slot_tempered_bead");

    public AffixTemplateItem() {
        super(Component.translatable(BASE_KEY + ".applies_to").withStyle(ChatFormatting.BLUE),
                Component.translatable("item.flaskborne.tempered_bead").withStyle(ChatFormatting.BLUE),
                Component.translatable(BASE_KEY + ".upgrade").withStyle(ChatFormatting.GRAY),
                Component.translatable(BASE_KEY + ".base_slot"),
                Component.translatable(BASE_KEY + ".additions_slot"),
                List.of(EMPTY_FLASK_SLOT),
                List.of(EMPTY_BEAD_SLOT));
    }

    /** Rolls a template that has none yet (server only, concept 9.2). */
    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slotId, boolean isSelected) {
        super.inventoryTick(stack, level, entity, slotId, isSelected);
        if (!level.isClientSide()) {
            AffixTemplates.roll(level.registryAccess(), stack, level.random);
        }
    }

    /**
     * "Generous Flask Template", "Flask Template of Clean Blood"; plain "Flask Template" without an affix or with one
     * that is gone or invalid. Our language files are not loaded on a dedicated server: the client picks the text then.
     */
    @Override
    public Component getName(ItemStack stack) {
        Component base = AffixTexts.ownLanguage() ? Component.translatable(BASE_KEY)
                : Component.translatableWithFallback(BASE_KEY, "Flask Template");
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
     * Before vanilla's lines: "Prefix"/"Suffix" in the affix color, the effect with value and range, the restrictions of
     * {@code applies_to}, "Not rolled yet" without a roll, a red line for an affix that is gone or invalid.
     */
    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        HolderLookup.Provider registries = context.registries();
        if (registries == null) {
            registries = Services.PLATFORM.currentRegistries();
        }
        ResolvedAffix affix = AffixTemplates.resolve(registries, stack);
        if (affix == null) {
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
                lines.add(Component.translatable("tooltip.flaskborne.affix_template.not_rolled").withStyle(ChatFormatting.DARK_GRAY));
            }
        }
        // vanilla's lines ("Applies to:", "Ingredients:"), but the ingredient named by the recipe the client knows
        // (flaskborne:flask_affix, a pack may change it); vanilla's text is a fixed field
        lines.add(Component.translatable(BASE_KEY + ".upgrade").withStyle(ChatFormatting.GRAY));
        lines.add(CommonComponents.EMPTY);
        lines.add(Component.translatable("item.minecraft.smithing_template.applies_to").withStyle(ChatFormatting.GRAY));
        lines.add(CommonComponents.space().append(
                Component.translatable(BASE_KEY + ".applies_to").withStyle(ChatFormatting.BLUE)));
        lines.add(Component.translatable("item.minecraft.smithing_template.ingredients").withStyle(ChatFormatting.GRAY));
        lines.add(CommonComponents.space().append(additionName().copy().withStyle(ChatFormatting.BLUE)));
    }

    /** Hint on the empty addition slot of the smithing table: "Add a Tempered Bead", or the recipe's own material. */
    @Override
    public Component getAdditionSlotDescription() {
        Component shown = FlaskAffixRecipe.shownAddition();
        return shown == null ? super.getAdditionSlotDescription()
                : Component.translatable(BASE_KEY + ".additions_slot.other", shown);
    }

    /** Name of the addition of the affix recipe (Tempered Bead unless a pack changed the recipe). */
    private static Component additionName() {
        Component shown = FlaskAffixRecipe.shownAddition();
        return shown != null ? shown : Component.translatable("item.flaskborne.tempered_bead");
    }

    /** The affix key of a template stack, or null. */
    @Nullable
    public static ResourceKey<AffixDefinition> affixKey(ItemStack stack) {
        return stack.get(AffixComponents.AFFIX);
    }
}
