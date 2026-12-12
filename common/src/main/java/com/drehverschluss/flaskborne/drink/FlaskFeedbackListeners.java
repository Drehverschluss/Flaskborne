package com.drehverschluss.flaskborne.drink;

import com.drehverschluss.flaskborne.Constants;
import com.drehverschluss.flaskborne.api.FlaskFeedback;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/** The listeners of {@code FlaskborneApi.addFeedbackListener}, called on the client thread. A failing listener is logged once and removed. */
public final class FlaskFeedbackListeners {
    private static final List<Consumer<FlaskFeedback>> LISTENERS = new CopyOnWriteArrayList<>();

    private FlaskFeedbackListeners() {}

    public static void add(Consumer<FlaskFeedback> listener) {
        LISTENERS.add(listener);
    }

    /** Client: what became of a key press on {@code slot}. */
    public static void fire(int slot, DrinkResult result) {
        if (LISTENERS.isEmpty()) {
            return;
        }
        FlaskFeedback feedback = new FlaskFeedback(slot, result);
        for (Consumer<FlaskFeedback> listener : LISTENERS) {
            try {
                listener.accept(feedback);
            } catch (RuntimeException | LinkageError e) {
                LISTENERS.remove(listener);
                Constants.LOG.error("A Flaskborne feedback listener failed and was removed: {}", listener, e);
            }
        }
    }
}
