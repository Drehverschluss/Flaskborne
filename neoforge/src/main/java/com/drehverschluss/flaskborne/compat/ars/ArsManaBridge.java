package com.drehverschluss.flaskborne.compat.ars;

import com.drehverschluss.flaskborne.compat.ManaPool;
import com.hollingsworth.arsnouveau.common.capability.ManaCap;
import com.hollingsworth.arsnouveau.setup.registry.CapabilityRegistry;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Mana of Ars Nouveau. Only created when the mod is loaded (this class is never loaded otherwise). Ars limits the mana to its
 * maximum itself; the maximum already has the mana its familiars reserve taken off. Ars sends its mana to the client only
 * every few ticks, so a change of the whole number (or reaching the maximum) marks the player and Ars' own packet goes out at
 * the end of the server tick, at most one per player and tick.
 */
public final class ArsManaBridge extends ManaPool {
    /** Players whose client needs Ars' packet (server thread only). */
    private final Set<UUID> changed = new HashSet<>();

    public ArsManaBridge() {
        super("ars_nouveau");
        NeoForge.EVENT_BUS.addListener(ServerTickEvent.Post.class, e -> flush(e.getServer()));
    }

    @Override
    protected void give(ServerPlayer player, double amount) {
        ManaCap cap = CapabilityRegistry.getMana(player);
        if (cap == null) {
            return;
        }
        double before = cap.getCurrentMana();
        double after = cap.addMana(amount);
        if (Math.floor(after) != Math.floor(before) || (after != before && after >= cap.getMaxMana())) {
            syncSoon(player);
        }
    }

    @Override
    protected double max(Player player) {
        ManaCap cap = CapabilityRegistry.getMana(player);
        return cap == null ? Double.NaN : cap.getMaxMana();
    }

    /** Ars' packet at the end of this tick (also after a bridge between Iron's and Ars passed mana on to Ars). */
    public void syncSoon(ServerPlayer player) {
        changed.add(player.getUUID());
    }

    private void flush(MinecraftServer server) {
        if (changed.isEmpty()) {
            return;
        }
        Set<UUID> players = Set.copyOf(changed);
        changed.clear();
        guarded("sync", () -> players.forEach(id -> {
            ServerPlayer player = server.getPlayerList().getPlayer(id);
            ManaCap cap = player == null || player.connection == null ? null : CapabilityRegistry.getMana(player);
            if (cap != null) {
                cap.syncToClient(player);
            }
        }));
    }
}
