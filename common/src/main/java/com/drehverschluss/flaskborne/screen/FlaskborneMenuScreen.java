package com.drehverschluss.flaskborne.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

/** Entry of the mod's config button (Perilscope's menu): the layout editor or the settings. No key of its own (concept 2.3). */
public final class FlaskborneMenuScreen extends Screen {
    private static final int BUTTON_WIDTH = 200;
    private static final int BUTTON_HEIGHT = 20;
    private static final int SPACING = 4;

    private final Screen parent;

    public FlaskborneMenuScreen(Screen parent) {
        super(Component.translatable("flaskborne.menu.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int x = (width - BUTTON_WIDTH) / 2;
        int y = height / 2 - BUTTON_HEIGHT - SPACING;
        addRenderableWidget(Button.builder(Component.translatable("flaskborne.menu.edit_layout"),
                        button -> minecraft.setScreen(new FlaskHudEditScreen(this)))
                .bounds(x, y, BUTTON_WIDTH, BUTTON_HEIGHT).build());
        addRenderableWidget(Button.builder(Component.translatable("flaskborne.menu.settings"),
                        button -> minecraft.setScreen(new FlaskConfigScreen(this)))
                .bounds(x, y + BUTTON_HEIGHT + SPACING, BUTTON_WIDTH, BUTTON_HEIGHT).build());
        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> onClose())
                .bounds(x, y + (BUTTON_HEIGHT + SPACING) * 3, BUTTON_WIDTH, BUTTON_HEIGHT).build());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(font, title, width / 2, height / 2 - 60, 0xFFFFFFFF);
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }
}
