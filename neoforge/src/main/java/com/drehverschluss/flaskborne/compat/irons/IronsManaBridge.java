package com.drehverschluss.flaskborne.compat.irons;

import com.drehverschluss.flaskborne.compat.ManaPool;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.registry.AttributeRegistry;
import io.redspace.ironsspellbooks.network.SyncManaPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Mana of Iron's Spells 'n Spellbooks. Only created when the mod is loaded (this class is never loaded otherwise). Writing
 * goes through {@code MagicData#setMana}: Iron's limits it to its maximum and fires its own event, so bridges to other mana
 * mods see it. Iron's own packet follows when the whole number changed, so its bar moves at once.
 */
public final class IronsManaBridge extends ManaPool {
    public IronsManaBridge() {
        super("irons_spellbooks");
    }

    @Override
    protected void give(ServerPlayer player, double amount) {
        MagicData data = MagicData.getPlayerMagicData(player);
        int before = (int) data.getMana();
        data.setMana((float) (data.getMana() + amount));
        if ((int) data.getMana() != before && player.connection != null) {
            PacketDistributor.sendToPlayer(player, new SyncManaPacket(data));
        }
    }

    /** The attribute {@code irons_spellbooks:max_mana}, synced to clients. */
    @Override
    protected double max(Player player) {
        return player.getAttributeValue(AttributeRegistry.MAX_MANA);
    }
}
