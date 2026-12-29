package com.drehverschluss.flaskborne.curios;

import com.drehverschluss.flaskborne.Constants;
import com.drehverschluss.flaskborne.affix.AffixRolls;
import com.drehverschluss.flaskborne.config.FlaskborneServerConfig;
import com.drehverschluss.flaskborne.flask.EquippedFlasks;
import com.drehverschluss.flaskborne.flask.Flasks;
import java.util.Objects;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.type.capability.ICurio;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

/**
 * Curio behaviour of the flask. Which items fit the slot is decided by the item tag {@code curios:flask}; this class
 * keeps the flask out of every other slot (it could otherwise get in through {@code #curios:curio}).
 * <p>
 * {@code flasks.onePerEffect}: {@link #canEquip} refuses a flask whose effect another flask slot already has. Every way
 * of equipping passes through it with a real slot context: dragging (Curios {@code DynamicStackHandler#isItemValid},
 * Accessories {@code AccessoriesBasedSlot#mayPlace} -> {@code AccessoriesAPI#canInsertIntoSlot}) and right click (Curios
 * {@code curioRightClick} checks {@code isItemValid} per slot; Accessories {@code canEquipAccessory} checks
 * {@code canInsertIntoSlot} per slot before it calls {@code canEquipFromUse(null)}).
 */
public final class FlaskCurio implements ICurioItem {
    public static void register() {
        CuriosApi.registerCurio(Flasks.item(), new FlaskCurio());
    }

    @Override
    public boolean canEquip(SlotContext slotContext, ItemStack stack) {
        // slotContext can be null when called from the Accessories compat layer: never touch it without a check
        if (slotContext == null || !Constants.SLOT_ID.equals(slotContext.identifier())) {
            return false;
        }
        // flasks.onePerEffect: the other flask slots count, this one not (its flask would be replaced)
        return !(slotContext.entity() instanceof Player player) || EquippedFlasks.mayEquip(player, slotContext.index(), stack);
    }

    @Override
    public boolean canEquipFromUse(SlotContext slotContext, ItemStack stack) {
        // right click equips into a free flask slot; the compat layer passes null here (phase 1, open point 8). The
        // slot itself is checked by canEquip with a real context (both Curios and Accessories, see the class comment)
        return true;
    }

    /**
     * {@code flasks.keepOnDeath} (read at the moment of death, so {@code /flaskborne reload} takes effect at once): true
     * = always kept (like Spell Engine's spell book slot), false = DEFAULT (the slot mod and the game rules decide).
     */
    @Override
    public ICurio.DropRule getDropRule(SlotContext slotContext, DamageSource source, boolean recentlyHit, ItemStack stack) {
        return FlaskborneServerConfig.keepOnDeath() ? ICurio.DropRule.ALWAYS_KEEP : ICurio.DropRule.DEFAULT;
    }

    /** Curios 9.5.1 still calls this deprecated variant (ItemizedCurioCapability), so it is overridden as well. */
    @Override
    @SuppressWarnings("removal")
    public ICurio.DropRule getDropRule(SlotContext slotContext, DamageSource source, int lootingLevel, boolean recentlyHit,
                                       ItemStack stack) {
        return getDropRule(slotContext, source, recentlyHit, stack);
    }

    /**
     * Rarity by definition for equipped flasks (server, phase 6.5) and, as a safeguard, the roll of a flask that got here
     * without an inventory tick after smithing (concept 10): only {@code stack.set} on the stack in the slot, so nothing is
     * unequipped and the charges stay (concept 3.1).
     */
    @Override
    public void curioTick(SlotContext slotContext, ItemStack stack) {
        if (slotContext != null && slotContext.entity() != null && !slotContext.entity().level().isClientSide()) {
            Flasks.alignRarity(slotContext.entity().level().registryAccess(), stack);
            AffixRolls.tick(stack, slotContext.entity());
        }
    }

    @Override
    public void onEquip(SlotContext slotContext, ItemStack prevStack, ItemStack stack) {
        if (isRealChange(prevStack, stack)) {
            Constants.LOG.debug("Flask equipped in slot {}: {}", slotContext == null ? "?" : slotContext.index() + 1, Flasks.key(stack));
        }
    }

    @Override
    public void onUnequip(SlotContext slotContext, ItemStack newStack, ItemStack stack) {
        if (isRealChange(stack, newStack)) {
            Constants.LOG.debug("Flask unequipped from slot {}: {}", slotContext == null ? "?" : slotContext.index() + 1, Flasks.key(stack));
        }
    }

    /**
     * A real change of the flask in the slot, not just new charges (Curios alone calls onUnequip/onEquip on every
     * change of the stack, phase 1 report 2.3): another item, or a flask with another definition.
     */
    static boolean isRealChange(ItemStack before, ItemStack after) {
        return !ItemStack.isSameItem(before, after) || !Objects.equals(Flasks.key(before), Flasks.key(after));
    }
}
