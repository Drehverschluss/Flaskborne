package com.drehverschluss.flaskborne.platform.services;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/**
 * Giving mana to a player through the mana mod (NeoForge: RunelessRPG). Without the mana mod the loader returns
 * {@link #NONE}, which does nothing; the mana flask definitions are not loaded then anyway.
 */
public interface IManaBridge {
    /** No mana mod installed: does nothing. */
    IManaBridge NONE = new IManaBridge() {
        @Override
        public boolean available() {
            return false;
        }

        @Override
        public void giveMana(ServerPlayer player, double amount) {
        }

        @Override
        public double maxMana(Player player) {
            return Double.NaN;
        }

        @Override
        public String toString() {
            return "no mana mod";
        }
    };

    /** Is a mana mod there. */
    boolean available();

    /**
     * Gives mana (server only). Pays off debt first and never goes above the maximum; nothing at the maximum. Never
     * causes the side effects of the mana mod's own potions (RunelessRPG: no Mana Sickness).
     */
    void giveMana(ServerPlayer player, double amount);

    /**
     * The player's max mana (base of {@code amount_percent}), NaN without a mana mod or where it is not known. Read on the
     * server at the moment of a sip, on the client for the tooltip.
     */
    double maxMana(Player player);

    /** Factor the mana mod uses to show mana (client only, 1 by default): tooltip numbers match its mana bar. */
    default double displayFactor() {
        return 1;
    }
}
