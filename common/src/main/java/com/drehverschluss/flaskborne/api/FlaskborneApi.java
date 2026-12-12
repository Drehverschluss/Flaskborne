package com.drehverschluss.flaskborne.api;

import com.drehverschluss.flaskborne.drink.FlaskFeedbackListeners;
import com.drehverschluss.flaskborne.flask.FlaskViews;
import com.drehverschluss.flaskborne.hud.ExternalFlaskDisplay;
import com.drehverschluss.flaskborne.hud.FlaskHud;
import com.drehverschluss.flaskborne.platform.Services;
import java.util.Objects;
import java.util.function.Consumer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Nullable;

/**
 * API of Flaskborne for HUD mods that draw the flask slots themselves (concept 4.6). Plain Java and vanilla types only,
 * the same on every loader. Check the installed version before you use it (it is new in Flaskborne 0.1.0) and keep all
 * calls in one class of your mod that is only loaded when Flaskborne is installed; see {@code docs/API.md}.
 * <p>
 * Every method says on which side it works. On a client, slot data is about the local player; a client knows the
 * running effects of the local player only.
 *
 * @apiNote Experimental: may still change in later versions.
 */
@ApiStatus.Experimental
public final class FlaskborneApi {
    private FlaskborneApi() {}

    /**
     * Client: another mod shows the flask slots, so Flaskborne's own HUD element is off and its layout editor only shows
     * a note (the saved layout and all other settings stay). The last call wins, whichever mod made it: give the display
     * back only if {@link #getExternalFlaskDisplay} is still your id. The id is kept until it is changed or the game is
     * closed, also across worlds and servers. Ignored on a dedicated server.
     *
     * @param modId id of the mod that shows the flasks (the editor shows its name), or null to give the display back to
     *              Flaskborne (a blank id counts as null)
     */
    @ApiStatus.Experimental
    public static void setExternalFlaskDisplay(@Nullable String modId) {
        ExternalFlaskDisplay.set(modId);
    }

    /**
     * Client: the id set with {@link #setExternalFlaskDisplay}, or null while Flaskborne shows the flasks itself (always
     * null on a dedicated server).
     */
    @ApiStatus.Experimental
    @Nullable
    public static String getExternalFlaskDisplay() {
        return ExternalFlaskDisplay.modId();
    }

    /**
     * Server and client: number of flask slots of the player (from the slot mod, Curios on NeoForge); 0 if the player has
     * none. Can change at any time (data packs, other mods), so ask again every frame or tick.
     */
    @ApiStatus.Experimental
    public static int getSlotCount(Player player) {
        return Services.SLOTS.count(Objects.requireNonNull(player, "player"));
    }

    /**
     * Server and client: slot {@code slot} (0 = slot 1) of the player, everything calculated (quality included). On the
     * server the running effect comes from the server's list; on a client only for the local player (else
     * {@link FlaskView#effectActive()} is false). Flaskborne's own HUD draws the same values.
     *
     * @return the view, {@link FlaskView#EMPTY} for an empty slot or a slot the player does not have
     */
    @ApiStatus.Experimental
    public static FlaskView getSlot(Player player, int slot) {
        return FlaskViews.of(Objects.requireNonNull(player, "player"), slot);
    }

    /**
     * Client: full text of the key of a slot as the controls screen shows it ("CTRL + 1", "STRG + 1"); empty for a slot
     * without a key (there are keys for slots 1 to 5) and on a dedicated server.
     */
    @ApiStatus.Experimental
    public static Component getKeyLabel(int slot) {
        if (!Services.PLATFORM.isClient() || slot < 0 || slot >= Services.keys().count()) {
            return Component.empty();
        }
        return Services.keys().keyMessage(slot);
    }

    /**
     * Client: short form of the key of a slot as Flaskborne's HUD shows it (at most 3 characters, capital letters, the
     * modifier as its first letter: "C1" for Ctrl + 1, "S1" for Strg + 1; same rules as Hudscope's key hints). Empty for a
     * slot without a key and on a dedicated server.
     */
    @ApiStatus.Experimental
    public static String getShortKeyLabel(int slot) {
        if (!Services.PLATFORM.isClient() || slot < 0 || slot >= Services.keys().count()) {
            return "";
        }
        return FlaskHud.shortKey(slot);
    }

    /**
     * Client: called on the client thread for every key press on a flask slot, with the result: drunk, empty slot (also
     * a key of a slot the player does not have), not enough charges, invalid flask (also one blocked by "one per
     * effect"). A listener that throws is logged and removed. Nothing happens on a dedicated server.
     */
    @ApiStatus.Experimental
    public static void addFeedbackListener(Consumer<FlaskFeedback> listener) {
        FlaskFeedbackListeners.add(Objects.requireNonNull(listener, "listener"));
    }
}
