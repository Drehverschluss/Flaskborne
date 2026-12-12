package com.drehverschluss.flaskborne.platform;

import com.drehverschluss.flaskborne.Constants;
import com.drehverschluss.flaskborne.compat.runelessrpg.RunelessManaBridge;
import com.drehverschluss.flaskborne.platform.services.IManaBridge;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.fml.ModList;

/**
 * {@link IManaBridge} on NeoForge: RunelessRPG if it is loaded, else {@link IManaBridge#NONE}. The RunelessRPG class
 * is only touched when the mod is there.
 */
public class NeoForgeManaBridge implements IManaBridge {
    private volatile IManaBridge delegate;

    private IManaBridge delegate() {
        IManaBridge d = delegate;
        if (d == null) {
            d = ModList.get().isLoaded("runelessrpg") ? new RunelessManaBridge() : IManaBridge.NONE;
            Constants.LOG.debug("Mana bridge: {}", d);
            delegate = d;
        }
        return d;
    }

    @Override
    public boolean available() {
        return delegate().available();
    }

    @Override
    public void giveMana(ServerPlayer player, double amount) {
        delegate().giveMana(player, amount);
    }

    @Override
    public double maxMana(Player player) {
        return delegate().maxMana(player);
    }

    @Override
    public double displayFactor() {
        return delegate().displayFactor();
    }
}
