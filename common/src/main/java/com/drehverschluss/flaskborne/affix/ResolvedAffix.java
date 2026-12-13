package com.drehverschluss.flaskborne.affix;

import net.minecraft.ChatFormatting;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceKey;
import org.jetbrains.annotations.Nullable;

/**
 * An affix of a stack looked up in the registry: which one, its roll and value, its texts and color. Built by
 * {@link Affixes#resolve}; name, tooltip and JEI read from it (concept 9.5), phases 10 and 11 will read the values.
 *
 * @param slot       the slot it sits in on the flask (on a template: the affix's own slot, prefix if unknown)
 * @param key        the affix key on the stack
 * @param definition the affix from the registry, null if it is gone (a pack removed the file)
 * @param roll       the roll, null on a template that is not rolled yet
 */
public record ResolvedAffix(AffixSlot slot, ResourceKey<AffixDefinition> key, @Nullable AffixDefinition definition,
                            @Nullable Float roll) {
    /** Color of the line for an affix that is gone or invalid. */
    public static final int PROBLEM_COLOR = 0xFF5555;

    /** The affix exists in the registry (valid or not). */
    public boolean known() {
        return definition != null;
    }

    /** The affix exists, is valid and sits in the slot of its type: only such affixes count (name, effect). */
    public boolean valid() {
        return definition != null && definition.isValid() && definition.slot() == slot;
    }

    /** The value of the roll; NaN without a roll, for a type without a value or an unknown affix. */
    public double value() {
        return definition == null || roll == null ? Double.NaN : definition.value(roll);
    }

    /** RGB color of the affix, red if it is gone. */
    public int color() {
        return definition != null ? definition.color() : PROBLEM_COLOR;
    }

    /** The word in names ("Generous", "of Clean Blood"). */
    public Component name() {
        return AffixTexts.name(key, slot);
    }

    /**
     * The effect text with the value ("+14% amount recovered"); without a roll with the range ("+10–20% amount
     * recovered"). Only for a known affix.
     */
    public MutableComponent description(@Nullable HolderLookup.Provider registries) {
        if (definition == null) {
            return problemLine();
        }
        Object valueText = null;
        if (definition.hasValue()) {
            valueText = roll == null ? AffixTexts.range(definition) : AffixTexts.format(value());
        }
        return AffixTexts.description(key, definition, valueText, registries);
    }

    /** "10–20" for a type with a value, null otherwise. */
    @Nullable
    public Component range() {
        return definition != null && definition.hasValue() ? AffixTexts.range(definition) : null;
    }

    /** Red line for an affix that is gone ("Unknown affix: …") or invalid ("Invalid affix: … (see the log)"). */
    public MutableComponent problemLine() {
        String which = definition == null ? "unknown" : "invalid";
        return Component.translatable("tooltip.flaskborne.affix." + which, key.location().toString())
                .withStyle(ChatFormatting.RED);
    }
}
