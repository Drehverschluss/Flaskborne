package com.drehverschluss.flaskborne.flask;

import com.drehverschluss.flaskborne.config.FlaskborneServerConfig;
import com.drehverschluss.flaskborne.platform.Services;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * The flasks in the flask slots of a player and which of them work. A flask works if its definition is valid and, with
 * {@code flasks.onePerEffect} on, no lower slot holds a working flask with the same effect (only the flask in the lower
 * slot drinks and gets charges; the other one counts as invalid until one of them is taken out).
 */
public final class EquippedFlasks {
    private EquippedFlasks() {}

    /**
     * One working flask in a slot.
     *
     * @param slot  slot index (0 = slot 1)
     * @param stack the stack in the slot itself (change charges on it, never replace it)
     * @param def   its valid definition
     * @param stats its numbers (quality and affixes, {@link FlaskStats})
     */
    public record Equipped(int slot, ItemStack stack, FlaskDefinition def, FlaskStats stats) {}

    /** All working flasks of the player, in slot order (server and client). */
    public static List<Equipped> working(Player player) {
        boolean onePerEffect = FlaskborneServerConfig.onePerEffect(player.level().isClientSide());
        List<Equipped> out = new ArrayList<>();
        int count = Services.SLOTS.count(player);
        for (int i = 0; i < count; i++) {
            ItemStack stack = Services.SLOTS.get(player, i);
            FlaskStats stats = Flasks.isFlask(stack) ? FlaskStats.of(player.registryAccess(), stack) : null;
            if (stats == null || !stats.valid()) {
                continue;
            }
            FlaskDefinition def = stats.definition();
            if (onePerEffect && out.stream().anyMatch(e -> e.def().effect().equals(def.effect()))) {
                continue;
            }
            out.add(new Equipped(i, stack, def, stats));
        }
        return out;
    }

    /**
     * With {@code flasks.onePerEffect} on: is the flask in this slot blocked because a lower slot holds a working flask
     * with the same effect? Always false with the option off.
     */
    public static boolean blockedByLowerSlot(Player player, int slot, FlaskDefinition def) {
        if (!FlaskborneServerConfig.onePerEffect(player.level().isClientSide())) {
            return false;
        }
        for (int i = 0; i < slot; i++) {
            FlaskDefinition other = Flasks.validDefinition(player.registryAccess(), Services.SLOTS.get(player, i));
            if (other != null && other.effect().equals(def.effect())) {
                return true;
            }
        }
        return false;
    }

    /**
     * Equip check for {@code flasks.onePerEffect}: may this stack go into slot {@code slot}? The other slots count, the
     * slot itself not (its flask is the one that would be replaced). Always true with the option off, for stacks that
     * are not a flask with a valid definition and for slots the player does not have.
     */
    public static boolean mayEquip(Player player, int slot, ItemStack stack) {
        if (!FlaskborneServerConfig.onePerEffect(player.level().isClientSide())) {
            return true;
        }
        FlaskDefinition def = Flasks.validDefinition(player.registryAccess(), stack);
        if (def == null) {
            return true;
        }
        int count = Services.SLOTS.count(player);
        for (int i = 0; i < count; i++) {
            if (i == slot) {
                continue;
            }
            FlaskDefinition other = Flasks.validDefinition(player.registryAccess(), Services.SLOTS.get(player, i));
            if (other != null && other.effect().equals(def.effect())) {
                return false;
            }
        }
        return true;
    }

    /** The effect id of a flask with a valid definition, else null (for log lines). */
    @Nullable
    public static ResourceLocation effectOf(Player player, ItemStack stack) {
        FlaskDefinition def = Flasks.validDefinition(player.registryAccess(), stack);
        return def == null ? null : def.effect();
    }
}
