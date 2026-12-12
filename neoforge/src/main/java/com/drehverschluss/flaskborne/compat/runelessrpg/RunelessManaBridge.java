package com.drehverschluss.flaskborne.compat.runelessrpg;

import com.drehverschluss.flaskborne.platform.services.IManaBridge;
import com.drehverschluss.runelessrpg.api.ManaChangeEvent;
import com.drehverschluss.runelessrpg.api.RunelessApi;
import net.minecraft.server.level.ServerPlayer;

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

    @Override
    public String toString() {
        return "RunelessRPG";
    }
}
