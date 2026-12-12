package com.drehverschluss.flaskborne.client;

import com.drehverschluss.flaskborne.Constants;
import com.drehverschluss.flaskborne.drink.DrinkResult;
import com.drehverschluss.flaskborne.drink.FlaskFeedbackListeners;
import com.drehverschluss.flaskborne.platform.Services;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.client.settings.KeyModifier;
import net.neoforged.neoforge.common.NeoForge;
import org.lwjgl.glfw.GLFW;

/**
 * The drink keys "Flask Slot 1-5", default Ctrl+1 to Ctrl+5 (concept 4.4). NeoForge gives a key with an active
 * modifier priority over the same key without one, so Ctrl+1 never selects hotbar slot 1 and Spell Engine never sees
 * the hotbar key down (phase 1 report 3).
 *
 * <p>One press = one sip. Vanilla also calls {@code KeyMapping.click} for the key repeat of the operating system
 * ({@code KeyboardHandler.keyPress}, action {@code GLFW_REPEAT}), so holding the key would count more clicks. A sip
 * therefore needs a real press ({@code GLFW_PRESS}) of the bound key since the last tick; extra clicks are dropped.
 */
public final class FlaskKeyMappings {
    /** Fixed number of keys: they exist before a datapack says how many slots there are (concept 4.4). */
    public static final int COUNT = 5;
    public static final String CATEGORY = "key.categories.flaskborne";

    private static final KeyMapping[] KEYS = new KeyMapping[COUNT];
    /** A real press of key i was seen since the last client tick. */
    private static final boolean[] PRESSED = new boolean[COUNT];

    static {
        for (int i = 0; i < COUNT; i++) {
            KEYS[i] = new KeyMapping("key.flaskborne.slot_" + (i + 1), KeyConflictContext.IN_GAME, KeyModifier.CONTROL,
                    InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_1 + i, CATEGORY);
        }
    }

    private FlaskKeyMappings() {}

    public static void register(IEventBus modBus) {
        modBus.addListener(RegisterKeyMappingsEvent.class, e -> {
            for (KeyMapping key : KEYS) {
                e.register(key);
            }
        });
        NeoForge.EVENT_BUS.addListener(InputEvent.Key.class, e -> {
            if (e.getAction() == GLFW.GLFW_PRESS) {
                for (int i = 0; i < COUNT; i++) {
                    if (KEYS[i].matches(e.getKey(), e.getScanCode())) {
                        PRESSED[i] = true;
                    }
                }
            }
        });
        NeoForge.EVENT_BUS.addListener(InputEvent.MouseButton.Post.class, e -> {
            if (e.getAction() == GLFW.GLFW_PRESS) {
                for (int i = 0; i < COUNT; i++) {
                    if (KEYS[i].matchesMouse(e.getButton())) {
                        PRESSED[i] = true;
                    }
                }
            }
        });
        NeoForge.EVENT_BUS.addListener(ClientTickEvent.Post.class, e -> tick());
    }

    /** Full text of the binding ("CTRL + 1"), empty for a slot without a key. */
    public static Component keyMessage(int slot) {
        return slot >= 0 && slot < COUNT ? KEYS[slot].getTranslatedKeyMessage() : Component.empty();
    }

    /** The key of a slot, null for a slot without one. */
    public static KeyMapping mapping(int slot) {
        return slot >= 0 && slot < COUNT ? KEYS[slot] : null;
    }

    private static void tick() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        // no sip with a screen open, while dead or spectating; clicks of that time are dropped
        boolean blocked = player == null || mc.getConnection() == null || mc.screen != null || player.isDeadOrDying()
                || player.isSpectator();
        for (int i = 0; i < COUNT; i++) {
            int clicks = 0;
            while (KEYS[i].consumeClick()) {
                clicks++;
            }
            boolean press = clicks > 0 && PRESSED[i];
            PRESSED[i] = false;
            if (clicks > 1 || (clicks > 0 && !press)) {
                Constants.LOG.debug("Flask key {}: {} click(s), real press: {} - extra clicks dropped", i + 1, clicks, press);
            }
            if (press && !blocked) {
                drink(player, i);
            }
        }
    }

    private static void drink(LocalPlayer player, int slot) {
        int slots = Services.SLOTS.count(player);
        if (slot >= slots) {
            // key for a slot this player does not have (e.g. Ctrl+3 with 2 slots): only the "empty" sound
            Constants.LOG.debug("Flask key {}: no such slot (flask slots: {})", slot + 1, slots);
            ClientPayloads.playEmpty();
            FlaskFeedbackListeners.fire(slot, DrinkResult.EMPTY_SLOT);
            return;
        }
        Services.NETWORK.sendDrink(slot);
    }
}
