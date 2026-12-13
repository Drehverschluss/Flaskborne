package com.drehverschluss.flaskborne.flask;

import com.drehverschluss.flaskborne.affix.AffixComponents.FlaskAffixes;
import com.drehverschluss.flaskborne.affix.AffixSlot;
import com.drehverschluss.flaskborne.affix.Affixes;
import com.drehverschluss.flaskborne.affix.ResolvedAffix;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * Everything a flask stack is, read in one place (concept 9.5): definition, quality and the affixes looked up in the
 * registry. Phase 9 only reads name, tooltip and JEI from it; the numbers (amount, charges, duration) still come from
 * {@link Flasks} and move here with the prefixes in phase 10.
 *
 * @param key        the definition key on the stack, null if there is none
 * @param definition the valid definition, null if it is gone or invalid
 * @param quality    quality in percent
 * @param prefix     the prefix looked up (also when it is gone: then {@link ResolvedAffix#known()} is false)
 * @param suffix     the suffix looked up
 */
public record FlaskStats(@Nullable ResourceKey<FlaskDefinition> key, @Nullable FlaskDefinition definition, int quality,
                         Optional<ResolvedAffix> prefix, Optional<ResolvedAffix> suffix) {

    public static FlaskStats of(@Nullable HolderLookup.Provider registries, ItemStack stack) {
        FlaskAffixes affixes = Affixes.of(stack);
        return new FlaskStats(Flasks.key(stack), Flasks.validDefinition(registries, stack), Flasks.quality(stack),
                affixes.prefix().map(e -> Affixes.resolve(registries, AffixSlot.PREFIX, e)),
                affixes.suffix().map(e -> Affixes.resolve(registries, AffixSlot.SUFFIX, e)));
    }

    public boolean valid() {
        return definition != null;
    }

    /** Prefix, then suffix (those that are on the stack, known or not). */
    public List<ResolvedAffix> affixes() {
        List<ResolvedAffix> out = new ArrayList<>(2);
        prefix.ifPresent(out::add);
        suffix.ifPresent(out::add);
        return out;
    }

    /** The affix of a slot if it is valid; an affix that is gone or invalid does nothing (and is left out of the name). */
    public Optional<ResolvedAffix> working(AffixSlot slot) {
        return (slot == AffixSlot.PREFIX ? prefix : suffix).filter(ResolvedAffix::valid);
    }
}
