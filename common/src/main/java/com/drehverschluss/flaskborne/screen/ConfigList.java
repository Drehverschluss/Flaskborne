package com.drehverschluss.flaskborne.screen;

import com.drehverschluss.flaskborne.config.ConfigKey;
import com.drehverschluss.flaskborne.config.ConfigSpec;
import com.drehverschluss.flaskborne.config.FlaskborneClientConfig;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.ContainerObjectSelectionList;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;

/**
 * The settings of the config screen, built from {@link FlaskborneClientConfig#SPEC}: a heading for every section, a row for
 * every key; the kind of the key decides about the widget (from Hudscope's ConfigList, same author, MIT).
 */
final class ConfigList extends ContainerObjectSelectionList<ConfigList.Row> {
    private static final int ROW_HEIGHT = 22;
    private static final int WIDGET_HEIGHT = 20;
    private static final int WIDGET_WIDTH = 126;
    private static final int MARGIN = 10;
    private static final int TEXT = 0xFFFFFFFF;
    private static final int TEXT_INACTIVE = 0xFFA0A0A0;
    private static final int HEADING = 0xFFF2D25C;

    ConfigList(Minecraft minecraft, int x, int y, int width, int height) {
        super(minecraft, width, height, y, ROW_HEIGHT);
        setX(x);
        for (ConfigSpec.Section section : FlaskborneClientConfig.SPEC.sections()) {
            addEntry(new Heading(ConfigTexts.section(section)));
            FlaskborneClientConfig.SPEC.keysOf(section.name()).forEach(this::addSetting);
        }
    }

    @Override
    public int getRowWidth() {
        return width - 2 * MARGIN;
    }

    @Override
    public int getRowLeft() {
        return getX() + MARGIN;
    }

    @Override
    protected int getScrollbarPosition() {
        return getRight() - SCROLLBAR_WIDTH;
    }

    private void addSetting(ConfigKey<?> key) {
        Component name = ConfigTexts.name(key);
        switch (key) {
            case ConfigKey.Bool k -> addEntry(new Setting(k, name, CycleButton.onOffBuilder(FlaskborneClientConfig.get(k)).displayOnlyValue()
                    .create(0, 0, WIDGET_WIDTH, WIDGET_HEIGHT, name, (button, value) -> set(k, value))));
            case ConfigKey.Choice<?> k -> addEntry(new Setting(k, name, choice(k, name)));
            case ConfigKey.Color k -> addEntry(new Setting(k, name, new ColorField(WIDGET_WIDTH, WIDGET_HEIGHT,
                    FlaskborneClientConfig.get(k), value -> set(k, value))));
            case ConfigKey.Int k -> addEntry(new Setting(k, name, new NumberSlider(WIDGET_WIDTH, WIDGET_HEIGHT, k.sliderMin(), k.sliderMax(),
                    FlaskborneClientConfig.get(k), value -> set(k, value))));
            default -> addEntry(new Setting(key, name, null));
        }
    }

    private <E extends Enum<E>> CycleButton<E> choice(ConfigKey.Choice<E> key, Component name) {
        return CycleButton.<E>builder(ConfigTexts::choice).withValues(key.allowed()).withInitialValue(FlaskborneClientConfig.get(key))
                .displayOnlyValue().create(0, 0, WIDGET_WIDTH, WIDGET_HEIGHT, name, (button, value) -> set(key, value));
    }

    private <T> void set(ConfigKey<T> key, T value) {
        FlaskborneClientConfig.preview(FlaskborneClientConfig.values().with(key, value));
        children().forEach(Row::update);
    }

    abstract static class Row extends ContainerObjectSelectionList.Entry<Row> {
        private final List<AbstractWidget> widgets;

        Row(AbstractWidget... widgets) {
            this.widgets = List.of(widgets);
        }

        void update() {}

        @Override
        public List<? extends GuiEventListener> children() {
            return widgets;
        }

        @Override
        public List<? extends NarratableEntry> narratables() {
            return widgets;
        }
    }

    private static final class Heading extends Row {
        private final Component text;

        private Heading(Component text) {
            this.text = text;
        }

        @Override
        public void render(GuiGraphics g, int index, int top, int left, int width, int height, int mouseX, int mouseY, boolean hovering,
                float partialTick) {
            g.drawCenteredString(Minecraft.getInstance().font, text, left + width / 2, top + 8, HEADING);
        }

        @Override
        public List<? extends NarratableEntry> narratables() {
            return List.of(new NarratableEntry() {
                @Override
                public NarrationPriority narrationPriority() {
                    return NarrationPriority.HOVERED;
                }

                @Override
                public void updateNarration(NarrationElementOutput output) {
                    output.add(NarratedElementType.TITLE, text);
                }
            });
        }
    }

    /** Name on the left, widget on the right. */
    private static final class Setting extends Row {
        private final ConfigKey<?> key;
        private final Component name;
        private final AbstractWidget widget;
        private Tooltip tooltip;
        private boolean active;

        private Setting(ConfigKey<?> key, Component name, AbstractWidget widget) {
            super(widget != null ? new AbstractWidget[] {widget} : new AbstractWidget[0]);
            this.key = key;
            this.name = name;
            this.widget = widget;
            update();
        }

        @Override
        void update() {
            Component inactive = ConfigTexts.inactive(key, FlaskborneClientConfig.values());
            active = inactive == null;
            tooltip = Tooltip.create(ConfigTexts.tooltip(key, inactive));
            if (widget != null) {
                widget.active = active;
                widget.setTooltip(tooltip);
            }
        }

        @Override
        public void render(GuiGraphics g, int index, int top, int left, int width, int height, int mouseX, int mouseY, boolean hovering,
                float partialTick) {
            Minecraft mc = Minecraft.getInstance();
            g.drawString(mc.font, name, left, top + (WIDGET_HEIGHT - mc.font.lineHeight) / 2 + 1, active ? TEXT : TEXT_INACTIVE);
            if (widget != null) {
                widget.setPosition(left + width - widget.getWidth(), top);
                widget.render(g, mouseX, mouseY, partialTick);
            }
            if (hovering && mc.screen != null && (widget == null || mouseX < widget.getX())) {
                mc.screen.setTooltipForNextRenderPass(tooltip.toCharSequence(mc));
            }
        }
    }
}
