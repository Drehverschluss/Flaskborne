package com.drehverschluss.flaskborne.screen;

import java.util.function.IntConsumer;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/** Slider for a whole number of the config (from Hudscope). A value beyond its ends (from the file) is shown and kept until the slider is moved. */
final class NumberSlider extends AbstractSliderButton {
    private final int min;
    private final int max;
    private final IntConsumer changed;
    private int number;

    NumberSlider(int width, int height, int min, int max, int number, IntConsumer changed) {
        super(0, 0, width, height, Component.empty(), Mth.clamp((number - min) / (double) (max - min), 0, 1));
        this.min = min;
        this.max = max;
        this.changed = changed;
        this.number = number;
        updateMessage();
    }

    @Override
    protected void updateMessage() {
        setMessage(Component.literal(String.valueOf(number)));
    }

    @Override
    protected void applyValue() {
        int next = (int) Math.round(min + value * (max - min));
        if (next != number) {
            number = next;
            changed.accept(next);
        }
    }
}
