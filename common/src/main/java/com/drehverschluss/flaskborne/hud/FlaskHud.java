package com.drehverschluss.flaskborne.hud;

import com.drehverschluss.flaskborne.Constants;
import com.drehverschluss.flaskborne.api.FlaskView;
import com.drehverschluss.flaskborne.config.FlaskborneClientConfig;
import com.drehverschluss.flaskborne.flask.FlaskViews;
import com.drehverschluss.flaskborne.platform.Services;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.level.GameType;

/**
 * The flask HUD element (concept 4.5): when it is drawn and what. The loader registers a HUD layer that calls
 * {@link #render} inside a try/catch and {@link #fail} on an error: the element is then off for the rest of the game
 * session (one ERROR line), the game goes on.
 */
public final class FlaskHud {
    /** Number of keys with a hint (the keys exist for slots 1 to 5). */
    public static final int KEYS = 5;

    private static volatile boolean failed;

    private FlaskHud() {}

    /** Drawing failed once: off until the game is restarted. */
    public static boolean failed() {
        return failed;
    }

    public static void fail(Throwable error) {
        if (!failed) {
            failed = true;
            Constants.LOG.error("Flaskborne: drawing the flask HUD failed, the flask slots are hidden for this game session", error);
        }
    }

    /**
     * Not drawn: config off, another mod shows the flasks (API), no player or spectator, GUI hidden (F1), no flask slot,
     * or no flask equipped with {@code hud.hideWithoutFlask}.
     */
    public static boolean shouldDraw(Minecraft mc) {
        if (failed || !FlaskborneClientConfig.enabled() || ExternalFlaskDisplay.isActive() || mc.options.hideGui) {
            return false;
        }
        LocalPlayer player = mc.player;
        if (player == null || mc.gameMode == null || mc.gameMode.getPlayerMode() == GameType.SPECTATOR) {
            return false;
        }
        int count = Services.SLOTS.count(player);
        if (count == 0) {
            return false;
        }
        if (FlaskborneClientConfig.hideWithoutFlask()) {
            for (int i = 0; i < count; i++) {
                if (!Services.SLOTS.get(player, i).isEmpty()) {
                    return true;
                }
            }
            return false;
        }
        return true;
    }

    /** The style of the client config. */
    public static FlaskHudRenderer.Style style() {
        return new FlaskHudRenderer.Style(FlaskborneClientConfig.frameStyle(), FlaskborneClientConfig.chargeStyle(),
                FlaskborneClientConfig.durationStyle());
    }

    /** The HUD layer. */
    public static void render(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        if (!shouldDraw(mc)) {
            return;
        }
        List<FlaskHudRenderer.Slot> slots = slots(mc.player);
        FlaskHudRenderer.Style style = style();
        FlaskHudLayout.Bounds bounds = FlaskHudLayout.bounds(slots.size(), style.frame(), FlaskborneClientConfig.anchor(),
                FlaskborneClientConfig.offsetX(), FlaskborneClientConfig.offsetY(), g.guiWidth(), g.guiHeight());
        FlaskHudRenderer.render(g, slots, style, bounds.x(), bounds.y());
    }

    /** The player's slots with their key hints. */
    public static List<FlaskHudRenderer.Slot> slots(LocalPlayer player) {
        int count = Services.SLOTS.count(player);
        List<FlaskHudRenderer.Slot> slots = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            slots.add(new FlaskHudRenderer.Slot(FlaskViews.of(player, i), keyHint(i)));
        }
        return slots;
    }

    /** Short key of a slot for the HUD, empty without a key, with {@code hud.keyHint} off and from slot 6 on. */
    public static String keyHint(int slot) {
        return FlaskborneClientConfig.keyHint() && slot < KEYS ? shortKey(slot) : "";
    }

    /** Short key of a slot (at most 3 characters), empty without a key. */
    public static String shortKey(int slot) {
        KeyMapping mapping = Services.keys().mapping(slot);
        return mapping == null ? "" : KeyLabels.of(mapping);
    }
}
