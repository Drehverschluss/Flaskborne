package com.drehverschluss.flaskborne.flask;

import com.drehverschluss.flaskborne.platform.Services;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

/**
 * A kind of effect a flask can have (life, mana, later utility effects).
 *
 * @param id          id used in the definition files ({@code "effect": "flaskborne:life"})
 * @param requiredMod mod that must be installed for this effect to work, or null
 * @param color       ARGB color of the particles of a sip (later utility kinds bring their own)
 * @param applier     what the effect does with an amount (server side, called once per credit step)
 */
public record FlaskEffect(ResourceLocation id, @Nullable String requiredMod, int color, Applier applier) {
    /** Gives an amount of this effect to a player (server only). */
    @FunctionalInterface
    public interface Applier {
        void apply(ServerPlayer player, double amount);
    }

    /** Is the effect usable in this game (its mod, if any, is installed). */
    public boolean available() {
        return requiredMod == null || Services.PLATFORM.isModLoaded(requiredMod);
    }

    /** Gives {@code amount} to the player; nothing for 0 or less. */
    public void apply(ServerPlayer player, double amount) {
        if (amount > 0) {
            applier.apply(player, amount);
        }
    }

    /** Translation key of the effect's name: {@code flask_effect.<namespace>.<path>} ("Life", "Mana"). */
    public String translationKey() {
        return "flask_effect." + id.getNamespace() + "." + id.getPath();
    }

    public Component displayName() {
        return Component.translatable(translationKey());
    }
}
