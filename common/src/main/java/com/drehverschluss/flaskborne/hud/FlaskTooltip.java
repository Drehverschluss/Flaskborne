package com.drehverschluss.flaskborne.hud;

import com.drehverschluss.flaskborne.platform.Services;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/**
 * Client part of the flask tooltip: a flask that sits in one of the local player's flask slots gets a line with the full
 * key of that slot ("Drink: CTRL + 1"). Recognised by the stack object itself (the slot screens show the stack of the
 * slot), so the same flask in the inventory gets no line. Installed by the client entry point
 * ({@code FlaskItem.setTooltipHook}), never on a dedicated server.
 */
public final class FlaskTooltip {
    private FlaskTooltip() {}

    public static void append(ItemStack stack, List<Component> lines) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        int count = Math.min(Services.SLOTS.count(player), FlaskHud.KEYS);
        for (int i = 0; i < count; i++) {
            if (Services.SLOTS.get(player, i) == stack) {
                KeyMapping mapping = Services.keys().mapping(i);
                if (mapping != null && !mapping.isUnbound()) {
                    lines.add(Component.translatable("tooltip.flaskborne.drink_key", Services.keys().keyMessage(i))
                            .withStyle(ChatFormatting.GRAY));
                }
                return;
            }
        }
    }
}
