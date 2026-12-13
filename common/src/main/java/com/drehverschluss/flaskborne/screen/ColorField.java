package com.drehverschluss.flaskborne.screen;

import com.drehverschluss.flaskborne.config.ConfigKey;
import java.util.function.IntConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;

/**
 * Text field for a color of the config ({@code #RRGGBB}) with a small preview at its right end. Only "#" and hex digits can
 * be typed; a complete color applies at once, an incomplete one shows red and keeps the last valid color.
 */
final class ColorField extends EditBox {
    private static final int TEXT = 0xFFE0E0E0;
    private static final int TEXT_INVALID = 0xFFFF5555;
    private static final int SWATCH = 10;

    private final IntConsumer changed;
    private int color;
    private boolean valid = true;
    private Tooltip baseTooltip;

    ColorField(int width, int height, int color, IntConsumer changed) {
        super(Minecraft.getInstance().font, 0, 0, width, height, Component.empty());
        this.changed = changed;
        this.color = color;
        setMaxLength(7);
        setFilter(text -> text.matches("#?[0-9A-Fa-f]{0,6}"));
        setValue(ConfigKey.Color.format(color));
        setResponder(this::typed);
    }

    private void typed(String text) {
        Integer rgb = ConfigKey.Color.parse(text.toUpperCase(java.util.Locale.ROOT));
        valid = rgb != null;
        setTextColor(valid ? TEXT : TEXT_INVALID);
        if (valid && rgb != color) {
            color = rgb;
            changed.accept(rgb);
        }
        applyTooltip();
    }

    @Override
    public void setTooltip(Tooltip tooltip) {
        baseTooltip = tooltip;
        applyTooltip();
    }

    private void applyTooltip() {
        super.setTooltip(valid ? baseTooltip : Tooltip.create(ConfigTexts.text("color.invalid")));
    }

    @Override
    public void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.renderWidget(g, mouseX, mouseY, partialTick);
        int x = getX() + getWidth() - SWATCH - 4;
        int y = getY() + (getHeight() - SWATCH) / 2;
        g.fill(x - 1, y - 1, x + SWATCH + 1, y + SWATCH + 1, 0xFF808080);
        g.fill(x, y, x + SWATCH, y + SWATCH, 0xFF000000 | color);
    }
}
