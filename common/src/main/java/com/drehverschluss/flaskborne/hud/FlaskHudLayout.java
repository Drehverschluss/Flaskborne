package com.drehverschluss.flaskborne.hud;

import com.drehverschluss.flaskborne.config.FrameStyle;
import net.minecraft.util.Mth;

/**
 * Sizes and position of the flask HUD element, in GUI pixels. The element is a row of slots with a band above them for
 * the key hints and a band below for the remaining time (both bands always count, so the slots do not jump when an
 * option changes). Anchor + offset as in Perilscope; the element never leaves the screen.
 */
public final class FlaskHudLayout {
    /** Free pixels between two slots. */
    public static final int GAP = 2;
    /** Band above the slots: a pixel font line with its outline (7) and one free pixel. */
    public static final int TOP_BAND = 8;
    /** Band below the slots, the same. */
    public static final int BOTTOM_BAND = 8;
    /** Number of slots shown in the editor when there is no player. */
    public static final int SAMPLE_SLOTS = 2;

    private FlaskHudLayout() {}

    /** Width and height of a socket. */
    public static int socket(FrameStyle style) {
        return style == FrameStyle.VANILLA ? 22 : 24;
    }

    /** Distance of the 16 x 16 item from the socket's corner (Hudscope: 4, vanilla hotbar: 3). */
    public static int itemInset(FrameStyle style) {
        return style == FrameStyle.VANILLA ? 3 : 4;
    }

    public static int width(int slots, FrameStyle style) {
        int n = Math.max(1, slots);
        return n * socket(style) + (n - 1) * GAP;
    }

    public static int height(FrameStyle style) {
        return TOP_BAND + socket(style) + BOTTOM_BAND;
    }

    /** Left edge of slot {@code index}'s socket relative to the element. */
    public static int slotX(int index, FrameStyle style) {
        return index * (socket(style) + GAP);
    }

    /**
     * Where the element is drawn.
     *
     * @return x, y, width, height
     */
    public static Bounds bounds(int slots, FrameStyle style, HudAnchor anchor, int offsetX, int offsetY, int screenWidth,
                                int screenHeight) {
        int w = width(slots, style);
        int h = height(style);
        int x = Mth.clamp(anchor.resolveX(screenWidth, w, offsetX), 0, Math.max(0, screenWidth - w));
        int y = Mth.clamp(anchor.resolveY(screenHeight, h, offsetY), 0, Math.max(0, screenHeight - h));
        return new Bounds(x, y, w, h);
    }

    /** Position and size of the element on screen, GUI pixels. */
    public record Bounds(int x, int y, int width, int height) {
        public boolean contains(double px, double py) {
            return px >= x && px < x + width && py >= y && py < y + height;
        }

        /** Top of the sockets. */
        public int socketY() {
            return y + TOP_BAND;
        }
    }
}
