package com.drehverschluss.flaskborne.flask;

import com.drehverschluss.flaskborne.platform.Services;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

/**
 * A kind of effect a flask can have (life, mana, later utility effects). The effect itself (what a sip does) comes in
 * phase 3; for now this is the id, the name for the tooltip and the mod it needs.
 *
 * @param id          id used in the definition files ({@code "effect": "flaskborne:life"})
 * @param requiredMod mod that must be installed for this effect to work, or null
 */
public record FlaskEffect(ResourceLocation id, @Nullable String requiredMod) {
    /** Is the effect usable in this game (its mod, if any, is installed). */
    public boolean available() {
        return requiredMod == null || Services.PLATFORM.isModLoaded(requiredMod);
    }

    /** Translation key of the effect's name: {@code flask_effect.<namespace>.<path>} ("Life", "Mana"). */
    public String translationKey() {
        return "flask_effect." + id.getNamespace() + "." + id.getPath();
    }

    public Component displayName() {
        return Component.translatable(translationKey());
    }
}
