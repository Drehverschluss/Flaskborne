package com.drehverschluss.flaskborne.screen;

import com.drehverschluss.flaskborne.config.ConfigValues;
import com.drehverschluss.flaskborne.config.FlaskborneClientConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;

/**
 * All settings of {@code client.json} (pattern of Hudscope's config screen). Every change is in effect at once
 * ({@link FlaskborneClientConfig#preview}) and written when the screen closes; "Cancel" puts the old values back first. In
 * a world the settings are a panel without blur that leaves the bottom of the screen free, so the real HUD element is the
 * preview (at its default place, bottom left).
 */
public final class FlaskConfigScreen extends Screen {
    private static final SystemToast.SystemToastId TOAST = new SystemToast.SystemToastId();
    private static final int PANEL_WIDTH = 310;
    private static final int PANEL_COLOR = 0xF0101010;
    private static final int TOP = 2;
    private static final int PAD = 3;
    private static final int BUTTON_HEIGHT = 20;
    private static final int TITLE_HEIGHT = 13;
    /** Free below the panel in a world: the HUD element at its default place. */
    private static final int FREE_BELOW = 44;

    private final Screen parent;
    private final ConfigValues before;
    private ConfigList list;
    private double scroll;
    private int left;
    private int bottom;
    private Button defaults;
    private boolean askDefaults;

    public FlaskConfigScreen(Screen parent) {
        super(ConfigTexts.text("title"));
        this.parent = parent;
        this.before = FlaskborneClientConfig.values();
    }

    private boolean inWorld() {
        return minecraft.level != null;
    }

    @Override
    protected void init() {
        boolean world = inWorld();
        left = (width - PANEL_WIDTH) / 2;
        bottom = world ? Math.max(height - FREE_BELOW, Math.min(height - TOP, 160)) : height - TOP;
        int x = left + PAD;
        int inner = PANEL_WIDTH - 2 * PAD;
        int y = TOP + TITLE_HEIGHT + (world ? 0 : TITLE_HEIGHT);
        int buttons = bottom - PAD - BUTTON_HEIGHT;
        list = new ConfigList(minecraft, left, y, PANEL_WIDTH, buttons - PAD - y);
        list.setScrollAmount(scroll);
        addRenderableWidget(list);

        int third = (inner - 2 * PAD) / 3;
        askDefaults = false;
        defaults = addRenderableWidget(Button.builder(ConfigTexts.text("defaults"), button -> defaults())
                .tooltip(Tooltip.create(ConfigTexts.text("defaults.tooltip"))).bounds(x, buttons, third, BUTTON_HEIGHT).build());
        addRenderableWidget(Button.builder(CommonComponents.GUI_CANCEL, button -> cancel())
                .tooltip(Tooltip.create(ConfigTexts.text("cancel.tooltip"))).bounds(x + third + PAD, buttons, third, BUTTON_HEIGHT).build());
        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> onClose())
                .bounds(x + inner - third, buttons, third, BUTTON_HEIGHT).build());
    }

    /** The first click asks, the second one does it. The layout (anchor, offsets) is reset too. */
    private void defaults() {
        if (askDefaults) {
            FlaskborneClientConfig.preview(ConfigValues.defaults(FlaskborneClientConfig.SPEC));
            rebuild();
        } else {
            askDefaults = true;
            defaults.setMessage(ConfigTexts.text("defaults.ask").withStyle(ChatFormatting.YELLOW));
        }
    }

    private void cancel() {
        FlaskborneClientConfig.preview(before);
        onClose();
    }

    private void rebuild() {
        scroll = list.getScrollAmount();
        rebuildWidgets();
    }

    @Override
    protected void repositionElements() {
        rebuild();
    }

    @Override
    public void removed() {
        if (!FlaskborneClientConfig.save()) {
            Minecraft mc = Minecraft.getInstance();
            mc.getToasts().addToast(SystemToast.multiline(mc, TOAST, ConfigTexts.text("title"),
                    ConfigTexts.text("not_saved", FlaskborneClientConfig.SPEC.displayPath())));
        }
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (askDefaults && !defaults.isMouseOver(mouseX, mouseY)) {
            askDefaults = false;
            defaults.setMessage(ConfigTexts.text("defaults"));
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        g.drawCenteredString(font, title, width / 2, TOP + PAD, 0xFFFFFFFF);
        if (!inWorld()) {
            g.drawCenteredString(font, ConfigTexts.text("no_preview").withStyle(ChatFormatting.GRAY), width / 2, TOP + TITLE_HEIGHT + 1,
                    0xFFFFFFFF);
        }
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        if (inWorld()) {
            g.fill(left, TOP, left + PANEL_WIDTH, bottom, PANEL_COLOR);
        } else {
            super.renderBackground(g, mouseX, mouseY, partialTick);
        }
    }

    @Override
    public boolean isPauseScreen() {
        // the HUD element keeps showing live values (remaining time) as the preview
        return false;
    }
}
