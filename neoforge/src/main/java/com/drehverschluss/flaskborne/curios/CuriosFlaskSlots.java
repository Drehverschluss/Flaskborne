package com.drehverschluss.flaskborne.curios;

import com.drehverschluss.flaskborne.Constants;
import com.drehverschluss.flaskborne.platform.services.IFlaskSlots;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler;

/**
 * Flask slots through the Curios API: {@code getStacksHandler("flask")} and the index (concept 4.2). Not
 * {@code findCurios}, which skips empty slots. With Accessories + compat layer the handler wraps the Accessories
 * container; the index is the same on server and client.
 */
public class CuriosFlaskSlots implements IFlaskSlots {
    @Nullable
    private static ICurioStacksHandler handler(Player player) {
        return CuriosApi.getCuriosInventory(player).flatMap(i -> i.getStacksHandler(Constants.SLOT_ID)).orElse(null);
    }

    @Override
    public int count(Player player) {
        ICurioStacksHandler handler = handler(player);
        return handler == null ? 0 : handler.getSlots();
    }

    @Override
    public ItemStack get(Player player, int index) {
        ICurioStacksHandler handler = handler(player);
        if (handler == null || index < 0 || index >= handler.getSlots()) {
            return ItemStack.EMPTY;
        }
        return handler.getStacks().getStackInSlot(index);
    }
}
