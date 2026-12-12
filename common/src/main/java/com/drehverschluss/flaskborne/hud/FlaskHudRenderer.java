package com.drehverschluss.flaskborne.hud;

import com.drehverschluss.flaskborne.Constants;
import com.drehverschluss.flaskborne.api.FlaskView;
import com.drehverschluss.flaskborne.config.ChargeStyle;
import com.drehverschluss.flaskborne.config.DurationStyle;
import com.drehverschluss.flaskborne.config.FrameStyle;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * Draws the flask slots (concept 4.5): socket, item, grey when it cannot be drunk, charges ({@link ChargeStyle}),
 * remaining time ({@link DurationStyle}, always inside the slot or in the band below it) and the key hint above it.
 * Used by the HUD layer and by the layout editor; everything comes from {@link FlaskView}s, so the HUD shows exactly
 * what the API reports.
 */
public final class FlaskHudRenderer {
    /** Hudscope's hotbar socket (cut from Hudscope's belt.png, see the phase 5 report). */
    public static final ResourceLocation SOCKET = Constants.id("hud/flask_socket");
    /** The vanilla hotbar sprite: one cell is cut out of it at runtime, so resource packs apply. */
    public static final ResourceLocation VANILLA_HOTBAR = ResourceLocation.withDefaultNamespace("hud/hotbar");
    private static final int HOTBAR_WIDTH = 182;
    private static final int HOTBAR_HEIGHT = 22;

    /** Brightness of a grey flask that cannot be drunk. */
    static final float GRAY_BRIGHTNESS = 0.6f;
    /** Brightness of the empty part of a flask with {@link ChargeStyle#FILL}. */
    static final float EMPTY_BRIGHTNESS = 0.32f;
    /** Dark ground of the bars (the empty part of Hudscope's effect bars). */
    static final int BAR_GROUND = 0xFF0E080E;
    /** Smallest height of one sip's segment in the charge bar for the notches to be drawn. */
    static final int SEGMENT_MIN = 2;
    static final int TEXT = 0xFFFFFFFF;
    static final int TEXT_ZERO = 0xFFA0A0A0;
    /** In front of the item, like vanilla's item decorations. */
    private static final float OVERLAY_Z = 200f;

    private FlaskHudRenderer() {}

    /**
     * One slot as it is drawn.
     *
     * @param view     the flask (or {@link FlaskView#EMPTY})
     * @param keyLabel short key hint, empty for none
     */
    public record Slot(FlaskView view, String keyLabel) {}

    /** Options of the drawing (from the client config, or the editor's preview). */
    public record Style(FrameStyle frame, ChargeStyle charges, DurationStyle duration) {}

    /** Draws all slots with the element's top left corner at {@code (x, y)}. */
    public static void render(GuiGraphics g, List<Slot> slots, Style style, int x, int y) {
        int socketY = y + FlaskHudLayout.TOP_BAND;
        for (int i = 0; i < slots.size(); i++) {
            socket(g, style.frame(), x + FlaskHudLayout.slotX(i, style.frame()), socketY);
        }
        for (int i = 0; i < slots.size(); i++) {
            int sx = x + FlaskHudLayout.slotX(i, style.frame());
            Slot slot = slots.get(i);
            if (!slot.view().isEmpty()) {
                flask(g, slot.view(), style, sx, socketY);
            }
        }
        // small texts of all slots in one go
        g.drawManaged(() -> {
            for (int i = 0; i < slots.size(); i++) {
                int sx = x + FlaskHudLayout.slotX(i, style.frame());
                texts(g, slots.get(i), style, sx, socketY);
            }
        });
    }

    private static void socket(GuiGraphics g, FrameStyle frame, int x, int y) {
        if (frame == FrameStyle.VANILLA) {
            // the first cell of the hotbar with its left border, closed with the hotbar's right border column
            g.blitSprite(VANILLA_HOTBAR, HOTBAR_WIDTH, HOTBAR_HEIGHT, 0, 0, x, y, 21, HOTBAR_HEIGHT);
            g.blitSprite(VANILLA_HOTBAR, HOTBAR_WIDTH, HOTBAR_HEIGHT, HOTBAR_WIDTH - 1, 0, x + 21, y, 1, HOTBAR_HEIGHT);
        } else {
            g.blitSprite(SOCKET, x, y, FlaskHudLayout.socket(frame), FlaskHudLayout.socket(frame));
        }
    }

    private static void flask(GuiGraphics g, FlaskView view, Style style, int sx, int sy) {
        int ix = sx + FlaskHudLayout.itemInset(style.frame());
        int iy = sy + FlaskHudLayout.itemInset(style.frame());
        g.renderItem(view.stack(), ix, iy);
        g.pose().pushPose();
        g.pose().translate(0f, 0f, OVERLAY_Z);
        // grey: cannot be drunk (too few charges, blocked by "one per effect", unknown flask)
        if (!view.drinkable()) {
            grey(g, view, ix, iy, 0, 16, GRAY_BRIGHTNESS);
        }
        if (view.valid() && style.charges() == ChargeStyle.FILL && view.chargeShare() < 1f) {
            fill(g, view, ix, iy);
        }
        if (view.valid()) {
            boolean durationBar = style.duration() == DurationStyle.BAR;
            if (style.charges() == ChargeStyle.BAR) {
                chargeBar(g, view, ix, iy, durationBar);
            }
            if (durationBar && view.effectActive()) {
                durationBar(g, view, ix, iy);
            }
            g.flush();
        }
        g.pose().popPose();
    }

    /** FILL: the missing share of the item's own height from the top, grey and dark. */
    private static void fill(GuiGraphics g, FlaskView view, int ix, int iy) {
        GrayItems.Gray gray = GrayItems.of(view.stack());
        int top = 0;
        int bottom = 16;
        if (gray != null && gray.bottom() > gray.top()) {
            // the item's opaque rows in GUI pixels (a 32 px texture is drawn at 16)
            top = gray.top() * 16 / gray.size();
            bottom = Mth.positiveCeilDiv(gray.bottom() * 16, gray.size());
        }
        int rows = Math.round((1f - view.chargeShare()) * (bottom - top));
        if (view.charges() > 0) {
            // anything left shows at least one row
            rows = Math.min(rows, bottom - top - 1);
        }
        if (rows > 0) {
            grey(g, view, ix, iy, 0, top + rows, EMPTY_BRIGHTNESS);
        }
    }

    /**
     * Greys rows {@code fromRow} to {@code toRow} (GUI pixels of the 16 x 16 item) with the given brightness: the grey icon
     * over the item, or, for models that are not one sprite, the item again in a dark shader colour.
     */
    private static void grey(GuiGraphics g, FlaskView view, int ix, int iy, int fromRow, int toRow, float brightness) {
        if (toRow <= fromRow) {
            return;
        }
        GrayItems.Gray gray = GrayItems.of(view.stack());
        g.flush();
        g.setColor(brightness, brightness, brightness, 1f);
        if (gray != null) {
            int size = gray.size();
            int v0 = fromRow * size / 16;
            int v1 = toRow * size / 16;
            g.blit(gray.texture(), ix, iy + fromRow, 16, toRow - fromRow, 0f, v0, size, v1 - v0, size, size);
        } else {
            g.enableScissor(ix, iy + fromRow, ix + 16, iy + toRow);
            g.pose().pushPose();
            g.pose().translate(0f, 0f, -OVERLAY_Z);
            g.renderItem(view.stack(), ix, iy);
            g.pose().popPose();
            g.disableScissor();
        }
        g.flush();
        g.setColor(1f, 1f, 1f, 1f);
    }

    /** BAR: 2 px over the two right columns, filled from the bottom in the effect colour, a mark at one sip. */
    private static void chargeBar(GuiGraphics g, FlaskView view, int ix, int iy, boolean durationBar) {
        int left = ix + 14;
        int top = iy;
        int bottom = iy + (durationBar ? 14 : 16);
        int height = bottom - top;
        g.fill(left, top, left + 2, bottom, BAR_GROUND);
        int filled = view.charges() <= 0 ? 0 : Mth.clamp(Mth.ceil(view.chargeShare() * height), 1, height);
        g.fill(left, bottom - filled, left + 2, bottom, 0xFF000000 | view.effectColor());
        // a notch at every sip: one segment = one sip, from the flask's own values (quality and later affixes included), so a
        // flask with more charges gets more segments; the last one is shorter if the charges are not a whole number of sips.
        // Dark in the filled part, a dim line in the effect colour in the empty part. No notches if a segment would be under 2 px.
        int perUse = view.chargesPerUse();
        int max = view.maxCharges();
        if (perUse > 0 && perUse < max && perUse * height >= SEGMENT_MIN * max) {
            int dim = dim(view.effectColor());
            for (int sip = perUse; sip < max; sip += perUse) {
                int mark = bottom - Mth.clamp(Math.round(sip / (float) max * height), 1, height - 1);
                boolean inFill = mark >= bottom - filled;
                g.fill(left, mark, left + 2, mark + 1, inFill ? BAR_GROUND : dim);
            }
        }
    }

    /** The colour at 45 % brightness, opaque. */
    private static int dim(int color) {
        int r = (color >> 16 & 0xFF) * 45 / 100;
        int gr = (color >> 8 & 0xFF) * 45 / 100;
        int b = (color & 0xFF) * 45 / 100;
        return 0xFF000000 | r << 16 | gr << 8 | b;
    }

    /** Duration BAR: 16 x 2 over the two lowest rows, dark ground, the colour shrinks from the right. */
    private static void durationBar(GuiGraphics g, FlaskView view, int ix, int iy) {
        int top = iy + 14;
        g.fill(ix, top, ix + 16, top + 2, BAR_GROUND);
        int width = Mth.clamp(Mth.ceil(16 * view.remainingShare()), 1, 16);
        g.fill(ix, top, ix + width, top + 2, 0xFF000000 | view.effectColor());
    }

    /** Key hint above the socket, COUNT bottom right in the item, TEXT time below the socket. */
    private static void texts(GuiGraphics g, Slot slot, Style style, int sx, int sy) {
        int size = FlaskHudLayout.socket(style.frame());
        if (!slot.keyLabel().isEmpty()) {
            int w = PixelFont.width(slot.keyLabel());
            PixelFont.draw(g, slot.keyLabel(), sx + (size - w) / 2, sy - FlaskHudLayout.TOP_BAND + 1, TEXT);
        }
        FlaskView view = slot.view();
        if (!view.valid()) {
            return;
        }
        if (style.duration() == DurationStyle.TEXT && view.effectActive()) {
            String time = time(view.remainingTicks());
            int w = PixelFont.width(time);
            PixelFont.draw(g, time, sx + (size - w) / 2, sy + size + 2, TEXT);
        }
        if (style.charges() == ChargeStyle.COUNT) {
            Font font = Minecraft.getInstance().font;
            String sips = String.valueOf(view.sips());
            int ix = sx + FlaskHudLayout.itemInset(style.frame());
            int iy = sy + FlaskHudLayout.itemInset(style.frame());
            g.pose().pushPose();
            g.pose().translate(0f, 0f, OVERLAY_Z);
            // like vanilla's item count
            g.drawString(font, sips, ix + 19 - 2 - font.width(sips), iy + 6 + 3, view.sips() > 0 ? TEXT : TEXT_ZERO, true);
            g.pose().popPose();
        }
    }

    /** Like Hudscope's effect times, rounded down: "0:45", "12:34", from one hour on "1H05", from ten hours on "12H". */
    public static String time(int ticks) {
        int seconds = ticks / 20;
        int minutes = seconds / 60;
        int hours = minutes / 60;
        if (hours >= 10) {
            return Math.min(hours, 99) + "H";
        }
        return hours > 0 ? hours + "H" + twoDigits(minutes % 60) : minutes + ":" + twoDigits(seconds % 60);
    }

    private static String twoDigits(int number) {
        return number < 10 ? "0" + number : String.valueOf(number);
    }
}
