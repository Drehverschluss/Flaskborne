package com.drehverschluss.flaskborne.flask;

import com.drehverschluss.flaskborne.platform.Services;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/**
 * A kind of effect a flask can have (life, mana, later utility effects).
 *
 * @param id          id used in the definition files ({@code "effect": "flaskborne:life"})
 * @param requiredMods one of these mods must be installed for this effect to work; empty = always works
 * @param color       ARGB color of the particles of a sip (later utility kinds bring their own)
 * @param applier     what the effect does with an amount (server side, called once per credit step)
 * @param maximum     the player's maximum of this effect (max life, max mana): the base of {@code amount_percent}
 */
public record FlaskEffect(ResourceLocation id, List<String> requiredMods, int color, Applier applier,
                          Maximum maximum) {
    /** Gives an amount of this effect to a player (server only). */
    @FunctionalInterface
    public interface Applier {
        void apply(ServerPlayer player, double amount);
    }

    /** The maximum a share ({@code amount_percent}) refers to. */
    public interface Maximum {
        /**
         * The player's maximum right now (server: any player; client: the local player), or NaN where it is not known
         * (for example the mana of another player on a client).
         */
        double of(Player player);

        /** Factor for numbers shown to the player (a mana mod may show mana in other units); 1 by default. */
        default double displayFactor() {
            return 1;
        }
    }

    /** Is the effect usable in this game (one of its mods, if it needs any, is installed). */
    public boolean available() {
        return requiredMods.isEmpty() || requiredMods.stream().anyMatch(Services.PLATFORM::isModLoaded);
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

    /**
     * The name after "% of" in tooltips: {@code flask_effect.<namespace>.<path>.max} ("max Life", German "max. Lebens"
     * in the genitive). Falls back to "max " + the name.
     */
    public Component maxName() {
        return Component.translatableWithFallback(translationKey() + ".max", "max " + displayName().getString());
    }
}
