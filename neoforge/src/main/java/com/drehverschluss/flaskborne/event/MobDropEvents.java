package com.drehverschluss.flaskborne.event;

import com.drehverschluss.flaskborne.Constants;
import com.drehverschluss.flaskborne.loot.MobDropRules;
import com.drehverschluss.flaskborne.loot.MobDrops;
import java.util.List;
import net.minecraft.world.entity.item.ItemEntity;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.TagsUpdatedEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;

/**
 * Events of the mob drop rules (concept 9.6; rules and rolling in {@link MobDrops}, common):
 * <ul>
 *   <li>{@code LivingDropsEvent} (server only, exactly once per death, also for the Ender Dragon and with Loot
 *       Integrations, phase 8 report 6.1), not when cancelled: the rolled items go into {@code event.getDrops()} at the
 *       place of the mob, like vanilla drops;</li>
 *   <li>{@code TagsUpdatedEvent}: the cached choice per entity type is forgotten (the rules select by tags).</li>
 * </ul>
 */
public final class MobDropEvents {
    private MobDropEvents() {}

    public static void register() {
        NeoForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, LivingDropsEvent.class, e -> {
            if (e.getEntity().level().isClientSide()) {
                return;
            }
            try {
                List<ItemEntity> drops = MobDrops.onDrops(e.getEntity(), e.getSource());
                if (!drops.isEmpty()) {
                    e.getDrops().addAll(drops);
                }
            } catch (RuntimeException ex) {
                Constants.LOG.error("Flaskborne mob drops for the death of {} failed", e.getEntity(), ex);
            }
        });
        NeoForge.EVENT_BUS.addListener(TagsUpdatedEvent.class, e -> MobDropRules.clearCache());
    }
}
