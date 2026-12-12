package com.drehverschluss.flaskborne.compat.runelessrpg;

import com.drehverschluss.flaskborne.platform.services.IManaBridge;
import com.drehverschluss.runelessrpg.api.ManaChangeEvent;
import com.drehverschluss.runelessrpg.api.RunelessApi;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/**
 * Mana through RunelessRPG. Only created when RunelessRPG is loaded (this class is never loaded otherwise).
 * {@code giveMana} pays off debt (Borrowed Power) and does nothing at max mana; it never causes Mana Sickness (only
 * RunelessRPG's mana potions do, {@code ManaRestoreEffect}). Not {@code addMana}: that one wipes the whole debt.
 */
public final class RunelessManaBridge implements IManaBridge {
    @Override
    public boolean available() {
        return true;
    }

    @Override
    public void giveMana(ServerPlayer player, double amount) {
        RunelessApi.giveMana(player, amount, ManaChangeEvent.Reason.API);
    }

    /** {@code runelessrpg:max_mana} (or the maximum of another mana storage); on the client only the local player's. */
    @Override
    public double maxMana(Player player) {
        return RunelessApi.getMaxMana(player);
    }

    /** RunelessRPG's display factor (client only, e.g. set by the Mana Bridge), so tooltip numbers match the mana bar. */
    @Override
    public double displayFactor() {
        return RunelessApi.getDisplayFactor();
    }

    @Override
    public String toString() {
        return "RunelessRPG";
    }
}
