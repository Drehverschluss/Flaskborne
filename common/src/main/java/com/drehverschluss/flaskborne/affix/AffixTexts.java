package com.drehverschluss.flaskborne.affix;

import com.drehverschluss.flaskborne.flask.FlaskEffect;
import com.drehverschluss.flaskborne.flask.FlaskEffects;
import com.drehverschluss.flaskborne.flask.FlaskItem;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffect;
import org.jetbrains.annotations.Nullable;

/**
 * Texts of affixes: the word in the name ({@code affix.<ns>.<id>}), the effect text ({@code affix.<ns>.<id>.desc}, or the
 * type's text {@code affix_type.<ns>.<type>.desc} if a pack gave its affix no text of its own), ranges and lists.
 */
public final class AffixTexts {
    /** A key of our own language files: if the running game knows it, our texts are loaded (client, integrated server). */
    private static final String OWN_KEY = "item.flaskborne.flask";

    private AffixTexts() {}

    /** Are Flaskborne's language files loaded here? False on a dedicated server (vanilla English only). */
    public static boolean ownLanguage() {
        return Language.getInstance().has(OWN_KEY);
    }

    /** {@code affix.<ns>.<path>} */
    public static String nameKey(ResourceKey<AffixDefinition> key) {
        return "affix." + key.location().getNamespace() + "." + key.location().getPath();
    }

    /**
     * The affix's word in names ("Generous", "of Clean Blood"). Without a text in the language files a word made from
     * the id ("Clean Blood", for a suffix "of Clean Blood"); on a dedicated server the client picks the text.
     */
    public static Component name(ResourceKey<AffixDefinition> key, @Nullable AffixSlot slot) {
        String nameKey = nameKey(key);
        String fallback = fallbackName(key.location(), slot);
        if (ownLanguage()) {
            return Language.getInstance().has(nameKey) ? Component.translatable(nameKey) : Component.literal(fallback);
        }
        return Component.translatableWithFallback(nameKey, fallback);
    }

    static String fallbackName(ResourceLocation id, @Nullable AffixSlot slot) {
        StringBuilder out = new StringBuilder();
        for (String word : id.getPath().split("[_/]")) {
            if (word.isEmpty()) {
                continue;
            }
            if (!out.isEmpty()) {
                out.append(' ');
            }
            out.append(word.substring(0, 1).toUpperCase(Locale.ROOT)).append(word.substring(1));
        }
        return slot == AffixSlot.SUFFIX ? "of " + out : out.toString();
    }

    /**
     * The effect text of an affix with its value ("+14% amount recovered"). {@code valueText} is the value as shown or,
     * on a template that is not rolled yet, the range; null for a type without a value.
     */
    public static MutableComponent description(ResourceKey<AffixDefinition> key, AffixDefinition def, @Nullable Object valueText,
                                               @Nullable HolderLookup.Provider registries) {
        AffixType<?> type = def.type();
        Object[] args = type == null || def.params() == null ? new Object[] {valueText == null ? "" : valueText}
                : type.argsOf(def.params(), valueText, registries);
        String own = nameKey(key) + ".desc";
        if (type != null && def.params() != null && ownLanguage() && !Language.getInstance().has(own)) {
            // a pack affix without a text of its own: the type's text
            return Component.translatable(type.descKeyOf(def.params()), args);
        }
        return Component.translatable(own, args);
    }

    /** "10–20" (whole numbers without ".0"). */
    public static MutableComponent range(AffixDefinition def) {
        return Component.translatable("tooltip.flaskborne.affix.range", format(def.min()), format(def.max()));
    }

    /** Whole numbers without ".0", otherwise one decimal with the separator of the language. */
    public static String format(double value) {
        return FlaskItem.format(value);
    }

    /**
     * The names of the effects in a mob effect tag, joined ("Slowness, Weakness and Mining Fatigue"). The names come
     * from the effects themselves (vanilla keys), so effects a pack adds to the tag are listed too. Without registries
     * or with an empty tag: the tag id.
     */
    public static Component effectList(TagKey<MobEffect> tag, @Nullable HolderLookup.Provider registries) {
        List<Component> names = new ArrayList<>();
        if (registries != null) {
            registries.lookup(Registries.MOB_EFFECT).flatMap(l -> l.get(tag)).ifPresent(set -> {
                for (Holder<MobEffect> effect : set) {
                    names.add(effect.value().getDisplayName());
                }
            });
        }
        if (names.isEmpty()) {
            return Component.literal("#" + tag.location());
        }
        return list(names);
    }

    /** "life flasks" for an effect kind ({@code flask_effect.<ns>.<path>.flasks}); falls back to "<Name> flasks". */
    public static Component effectFlasks(ResourceLocation effectId) {
        FlaskEffect effect = FlaskEffects.get(effectId);
        String key = "flask_effect." + effectId.getNamespace() + "." + effectId.getPath() + ".flasks";
        String name = effect != null ? effect.displayName().getString() : effectId.toString();
        return Component.translatableWithFallback(key, name + " flasks");
    }

    /** "A", "A and B", "A, B and C" (the words come from the language file). */
    public static Component list(List<Component> parts) {
        if (parts.isEmpty()) {
            return Component.empty();
        }
        if (parts.size() == 1) {
            return parts.get(0);
        }
        MutableComponent head = parts.get(0).copy();
        for (int i = 1; i < parts.size() - 1; i++) {
            head = Component.translatable("flaskborne.list.more", head, parts.get(i));
        }
        return Component.translatable("flaskborne.list.last", head, parts.get(parts.size() - 1));
    }
}
