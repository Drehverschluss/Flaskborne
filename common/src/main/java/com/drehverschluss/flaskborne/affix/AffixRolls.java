package com.drehverschluss.flaskborne.affix;

import com.drehverschluss.flaskborne.affix.AffixComponents.Entry;
import com.drehverschluss.flaskborne.affix.AffixComponents.PendingAffix;
import com.drehverschluss.flaskborne.flask.FlaskDefinition;
import com.drehverschluss.flaskborne.flask.Flasks;
import java.util.Optional;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * The roll after smithing (concept 10). The smithing table only marks the flask ({@link AffixComponents#PENDING_AFFIX}); the
 * affix and its value are drawn here, on the server, the moment a player takes the flask out
 * ({@link com.drehverschluss.flaskborne.flask.FlaskItem#onCraftedBy}). Template and material are used up in the same step, so
 * nobody can look at a result and take the template back, and the client never learns anything in advance. Everything that
 * does not come by there (a shift-click, flasks smithed by a machine or left open by 0.3.0) rolls in the first tick in a
 * player's inventory or flask slot.
 */
public final class AffixRolls {
    private AffixRolls() {}

    /** Can a random template of this kind give this flask anything? No random numbers. */
    public static boolean canRoll(@Nullable HolderLookup.Provider registries, AffixSlot slot, FlaskDefinition flask) {
        return !Affixes.drawableFor(registries, slot, flask).isEmpty();
    }

    /**
     * Rolls if a roll is open (server only), with a quiet sound at the holder. Called when the flask is taken out of the
     * smithing table and, as a safety net, in every tick of a flask in an inventory or a flask slot.
     */
    public static void tick(ItemStack stack, Entity holder) {
        if (holder.level().isClientSide() || !stack.has(AffixComponents.PENDING_AFFIX)) {
            return;
        }
        if (roll(holder.level().registryAccess(), stack, holder.level().random) != null) {
            holder.level().playSound(null, holder.getX(), holder.getY(), holder.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME,
                    SoundSource.PLAYERS, 0.5F, 1.2F);
        }
    }

    /**
     * Draws the open affix: by weight from those that fit the flask (or the fixed one of the template), its value evenly from
     * 0 to 1, and removes the mark in the same step. The other slot, quality, charges (cut to a lower maximum, never filled
     * up) and all other components stay. If nothing fits any more (a pack changed its files), only the mark goes and the old
     * affix stays.
     *
     * @return what was drawn, null if nothing was (no open roll, nothing fits, registries not known)
     */
    @Nullable
    public static Entry roll(@Nullable HolderLookup.Provider registries, ItemStack stack, RandomSource random) {
        PendingAffix pending = stack.get(AffixComponents.PENDING_AFFIX);
        if (pending == null || registries == null) {
            return null;
        }
        ResourceKey<AffixDefinition> key = draw(registries, stack, pending, random);
        if (key == null) {
            stack.remove(AffixComponents.PENDING_AFFIX);
            return null;
        }
        Entry entry = new Entry(key, random.nextFloat());
        Flasks.changeKeepingCharges(registries, stack, s -> {
            Affixes.set(s, pending.slot(), Optional.of(entry));
            s.remove(AffixComponents.PENDING_AFFIX);
        });
        return entry;
    }

    @Nullable
    private static ResourceKey<AffixDefinition> draw(HolderLookup.Provider registries, ItemStack stack, PendingAffix pending,
                                                     RandomSource random) {
        FlaskDefinition flask = Flasks.validDefinition(registries, stack);
        if (flask == null) {
            return null;
        }
        if (pending.affix().isPresent()) {
            ResourceKey<AffixDefinition> key = pending.affix().get();
            return Affixes.lookup(registries, key)
                    .filter(def -> Affixes.whyNot(key, def, flask) == null && def.slot() == pending.slot())
                    .map(def -> key).orElse(null);
        }
        return Affixes.pick(Affixes.drawableFor(registries, pending.slot(), flask), random);
    }
}
