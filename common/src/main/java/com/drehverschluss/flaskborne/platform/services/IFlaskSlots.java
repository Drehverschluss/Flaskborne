package com.drehverschluss.flaskborne.platform.services;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * The flask slots of a player ("slot 1 to N"), behind the loader's slot mod (NeoForge: Curios, also when Curios runs
 * on Accessories through the compat layer). Usable on server and client; index 0 is slot 1 on both sides.
 * To change charges, change the returned stack itself ({@code stack.set}); never put a new stack into the slot.
 */
public interface IFlaskSlots {
    /** Number of flask slots of this player; 0 if the player has no flask slot. */
    int count(Player player);

    /** The stack in slot {@code index} (0 = slot 1); empty if the slot is empty or does not exist. */
    ItemStack get(Player player, int index);

    /** Does the player have at least one flask slot. */
    default boolean hasSlot(Player player) {
        return count(player) > 0;
    }
}
