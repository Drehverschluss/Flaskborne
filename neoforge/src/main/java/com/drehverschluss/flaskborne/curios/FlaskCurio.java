package com.drehverschluss.flaskborne.curios;

import com.drehverschluss.flaskborne.Constants;
import com.drehverschluss.flaskborne.flask.Flasks;
import java.util.Objects;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.type.capability.ICurio;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

/**
 * Curio behaviour of the flask. Which items fit the slot is decided by the item tag {@code curios:flask}; this class
 * keeps the flask out of every other slot (it could otherwise get in through {@code #curios:curio}).
 */
public final class FlaskCurio implements ICurioItem {
    /**
     * Flasks stay in their slot on death (like Spell Engine's spell book slot). Becomes a server config option in
     * phase 4 (concept 2.2, "Tod"); until then always on.
     */
    static final boolean KEEP_ON_DEATH = true;

    public static void register() {
        CuriosApi.registerCurio(Flasks.item(), new FlaskCurio());
    }

    @Override
    public boolean canEquip(SlotContext slotContext, ItemStack stack) {
        // slotContext can be null when called from the Accessories compat layer: never touch it without a check
        return slotContext != null && Constants.SLOT_ID.equals(slotContext.identifier());
    }

    @Override
    public boolean canEquipFromUse(SlotContext slotContext, ItemStack stack) {
        // right click equips into a free flask slot; the compat layer passes null here (phase 1, open point 8)
        return true;
    }

    @Override
    public ICurio.DropRule getDropRule(SlotContext slotContext, DamageSource source, boolean recentlyHit, ItemStack stack) {
        return KEEP_ON_DEATH ? ICurio.DropRule.ALWAYS_KEEP : ICurio.DropRule.DEFAULT;
    }

    /** Curios 9.5.1 still calls this deprecated variant (ItemizedCurioCapability), so it is overridden as well. */
    @Override
    @SuppressWarnings("removal")
    public ICurio.DropRule getDropRule(SlotContext slotContext, DamageSource source, int lootingLevel, boolean recentlyHit,
                                       ItemStack stack) {
        return getDropRule(slotContext, source, recentlyHit, stack);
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
