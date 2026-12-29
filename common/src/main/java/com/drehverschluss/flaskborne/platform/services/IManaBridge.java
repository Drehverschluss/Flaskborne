package com.drehverschluss.flaskborne.platform.services;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/**
 * Giving mana to a player through the installed mana mods (NeoForge: RunelessRPG, Iron's Spells 'n Spellbooks, Ars Nouveau).
 * Without a mana mod the loader uses {@link #NONE}, which does nothing; the mana flask definitions are not loaded then
 * anyway. With several separate pools the amount counts in the units of the first one and every other pool gets the same
 * share of its own maximum.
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
     * server at the moment of a sip, on the client for the tooltip. With several separate pools: the maximum of the first one
     * on the server, NaN on the client (the tooltip then shows only the share).
     */
    double maxMana(Player player);

    /** Factor the mana mod uses to show mana (client only, 1 by default): tooltip numbers match its mana bar. */
    default double displayFactor() {
        return 1;
    }
}
