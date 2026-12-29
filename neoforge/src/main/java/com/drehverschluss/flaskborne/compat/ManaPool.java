package com.drehverschluss.flaskborne.compat;

import com.drehverschluss.flaskborne.Constants;
import com.drehverschluss.flaskborne.platform.services.IManaBridge;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/**
 * The mana of one other mod whose classes may change: every call is guarded. If one fails (another version of the mod), one
 * WARN line says so and only this mod's mana is left out from then on.
 */
public abstract class ManaPool implements IManaBridge {
    private final String modId;
    private volatile boolean broken;

    protected ManaPool(String modId) {
        this.modId = modId;
    }

    /** Gives mana, limited to the maximum by the mod itself (server only). */
    protected abstract void give(ServerPlayer player, double amount) throws Throwable;

    /** The player's max mana, NaN if it is not known. */
    protected abstract double max(Player player) throws Throwable;

    @Override
    public final boolean available() {
        return !broken;
    }

    @Override
    public final void giveMana(ServerPlayer player, double amount) {
        guarded("giving mana", () -> give(player, amount));
    }

    @Override
    public final double maxMana(Player player) {
        double[] max = {Double.NaN};
        guarded("reading the max mana", () -> max[0] = max(player));
        return max[0];
    }

    @FunctionalInterface
    protected interface Call {
        void run() throws Throwable;
    }

    protected final void guarded(String what, Call call) {
        if (broken) {
            return;
        }
        try {
            call.run();
        } catch (Throwable t) {
            broken = true;
            Constants.LOG.warn("Mana flasks can no longer fill the mana of {}: {} failed (a version Flaskborne does not know?)",
                    modId, what, t);
        }
    }
}
