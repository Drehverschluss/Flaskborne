package com.drehverschluss.flaskborne.flask;

import com.drehverschluss.flaskborne.affix.AffixSlot;
import com.drehverschluss.flaskborne.affix.ResolvedAffix;
import com.drehverschluss.flaskborne.api.FlaskAffixView;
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
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

/**
 * Builds the {@link FlaskView} of a slot from {@link FlaskStats}: the one calculation behind the API and Flaskborne's own HUD. The running
 * effect and the effect window come from the server's list on the server and from {@link ClientFlaskState} on the client
 * (only the local player's; for other players a client knows none).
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
        FlaskStats stats = Flasks.isFlask(stack) ? FlaskStats.of(player.registryAccess(), stack) : null;
        FlaskDefinition def = stats == null ? null : stats.definition();
        FlaskEffect effect = def == null ? null : FlaskEffects.get(def.effect());
        SlotTiming timing = timing(player, slot);
        long gameTime = player.level().getGameTime();
        int remaining = timing == null ? 0 : (int) Math.min(Integer.MAX_VALUE, timing.remaining(gameTime));
        int total = remaining <= 0 ? 0 : timing.totalTicks();
        float share = remaining <= 0 ? 0f : timing.remainingShare(gameTime);
        int windowRemaining = timing == null ? 0 : (int) Math.min(Integer.MAX_VALUE, timing.windowRemaining(gameTime));
        int windowTotal = windowRemaining <= 0 ? 0 : timing.windowTicks();
        List<FlaskAffixView> affixes = stats == null ? List.of() : affixViews(stats, player);
        if (def == null || effect == null || !effect.available()) {
            return new FlaskView(slot, stack, false, id, null, 0, 0, 0, 0, false, false, remaining > 0, remaining, total, share,
                    0, 0f, 0, 0f, affixes, windowRemaining, windowTotal);
        }
        int charges = Flasks.charges(stack, stats);
        boolean blocked = EquippedFlasks.blockedByLowerSlot(player, slot, def);
        boolean drinkable = !blocked && charges >= stats.chargesPerUse();
        double amount = stats.amount(Flasks.maximum(def, player));
        return new FlaskView(slot, stack, true, id, def.effect(), effect.color(), charges, stats.maxCharges(),
                stats.chargesPerUse(), drinkable, blocked, remaining > 0, remaining, total, share, amount,
                (float) stats.amountPercent(), stats.durationTicks(), stats.instantShare(), affixes, windowRemaining, windowTotal);
    }

    /** The affixes of the flask for the API: value, the tooltip line and its color, and whether it works. */
    private static List<FlaskAffixView> affixViews(FlaskStats stats, Player player) {
        List<FlaskAffixView> out = new ArrayList<>(2);
        for (ResolvedAffix affix : stats.affixes()) {
            FlaskAffixView.Slot slot = affix.slot() == AffixSlot.SUFFIX ? FlaskAffixView.Slot.SUFFIX : FlaskAffixView.Slot.PREFIX;
            boolean active = stats.definition() != null ? affix.worksOn(stats.definition()) : affix.valid();
            Component text;
            if (!affix.valid()) {
                text = affix.problemLine();
            } else if (!active) {
                text = affix.misfitLine(stats.definition());
            } else {
                text = affix.description(player.registryAccess());
            }
            out.add(new FlaskAffixView(slot, affix.key().location(), affix.valid() ? affix.value() : Double.NaN, text,
                    active ? affix.color() : ResolvedAffix.PROBLEM_COLOR, active));
        }
        return out;
    }

    @Nullable
    private static SlotTiming timing(Player player, int slot) {
        if (player instanceof ServerPlayer serverPlayer) {
            SlotTiming timing = FlaskRecoveries.of(serverPlayer).timings().get(slot);
            return timing != null && timing.active(player.level().getGameTime()) ? timing : null;
        }
        if (player.level().isClientSide() && player.isLocalPlayer()) {
            return ClientFlaskState.timing(slot, player.level().getGameTime());
        }
        return null;
    }
}
