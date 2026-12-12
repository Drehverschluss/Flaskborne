package com.drehverschluss.flaskborne.recycle;

import java.util.List;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** A recycling item with one tooltip line that says what it is good for ({@code tooltip.flaskborne.<item>}). */
public class MaterialItem extends Item {
    private final String tooltipKey;
    private final Supplier<Object[]> tooltipArgs;

    public MaterialItem(Properties properties, String tooltipKey, Supplier<Object[]> tooltipArgs) {
        super(properties);
        this.tooltipKey = tooltipKey;
        this.tooltipArgs = tooltipArgs;
    }

    public MaterialItem(Properties properties, String tooltipKey) {
        this(properties, tooltipKey, () -> new Object[0]);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable(tooltipKey, tooltipArgs.get()).withStyle(ChatFormatting.GRAY));
    }
}
