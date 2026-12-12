package com.drehverschluss.flaskborne.flask;

import com.drehverschluss.flaskborne.api.FlaskView;
import com.drehverschluss.flaskborne.drink.ClientFlaskState;
import com.drehverschluss.flaskborne.drink.FlaskRecoveries;
import com.drehverschluss.flaskborne.drink.SlotTiming;
import com.drehverschluss.flaskborne.platform.Services;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * Builds the {@link FlaskView} of a slot: the one calculation behind the API and Flaskborne's own HUD. The running
 * effect comes from the server's list on the server and from {@link ClientFlaskState} on the client (only the local
 * player's; for other players a client knows no running effect).
 */
public final class FlaskViews {
    private FlaskViews() {}

    public static FlaskView of(Player player, int slot) {
        if (slot < 0 || slot >= Services.SLOTS.count(player)) {
            return FlaskView.EMPTY;
        }
        return of(player, slot, Services.SLOTS.get(player, slot));
    }

    /** The view of {@code stack} as if it were in {@code slot} (also used for the samples of the layout editor). */
    public static FlaskView of(Player player, int slot, ItemStack stack) {
        if (stack.isEmpty()) {
            return FlaskView.EMPTY;
        }
        ResourceKey<FlaskDefinition> key = Flasks.key(stack);
        ResourceLocation id = key == null ? null : key.location();
        FlaskDefinition def = Flasks.validDefinition(player.registryAccess(), stack);
        FlaskEffect effect = def == null ? null : FlaskEffects.get(def.effect());
        SlotTiming timing = timing(player, slot);
        long gameTime = player.level().getGameTime();
        int remaining = timing == null ? 0 : (int) Math.min(Integer.MAX_VALUE, timing.remaining(gameTime));
        int total = timing == null ? 0 : timing.totalTicks();
        float share = timing == null ? 0f : timing.remainingShare(gameTime);
        if (def == null || effect == null || !effect.available()) {
            return new FlaskView(slot, stack, false, id, null, 0, 0, 0, 0, false, false, remaining > 0, remaining, total, share,
                    0, 0f);
        }
        int charges = Flasks.charges(stack, def);
        int max = Flasks.maxCharges(def, Flasks.quality(stack));
        boolean blocked = EquippedFlasks.blockedByLowerSlot(player, slot, def);
        boolean drinkable = !blocked && charges >= def.chargesPerUse();
        int quality = Flasks.quality(stack);
        double amount = Flasks.amount(def, quality, Flasks.maximum(def, player));
        float percent = (float) (def.amountPercent() * Flasks.qualityFactor(quality));
        return new FlaskView(slot, stack, true, id, def.effect(), effect.color(), charges, max, def.chargesPerUse(), drinkable,
                blocked, remaining > 0, remaining, total, share, amount, percent);
    }

    @Nullable
    private static SlotTiming timing(Player player, int slot) {
        if (player instanceof ServerPlayer serverPlayer) {
            SlotTiming timing = FlaskRecoveries.of(serverPlayer).timings().get(slot);
            return timing != null && timing.remaining(player.level().getGameTime()) > 0 ? timing : null;
        }
        if (player.level().isClientSide() && player.isLocalPlayer()) {
            return ClientFlaskState.timing(slot, player.level().getGameTime());
        }
        return null;
    }
}
