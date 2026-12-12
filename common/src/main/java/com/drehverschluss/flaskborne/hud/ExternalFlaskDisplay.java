package com.drehverschluss.flaskborne.hud;

import com.drehverschluss.flaskborne.Constants;
import com.drehverschluss.flaskborne.platform.Services;
import org.jetbrains.annotations.Nullable;

/**
 * Id of the mod that shows the flask slots instead of Flaskborne (null = Flaskborne's own HUD element). While it is set,
 * the own element is not drawn and the layout editor only shows a note; the saved layout is not touched. Plain class
 * without client imports; ignored on a dedicated server. Pattern of RunelessRPG's {@code ExternalManaDisplay}.
 */
public final class ExternalFlaskDisplay {
    @Nullable
    private static volatile String modId;

    private ExternalFlaskDisplay() {}

    @Nullable
    public static String modId() {
        return modId;
    }

    public static boolean isActive() {
        return modId != null;
    }

    /** The last call wins; null or a blank id gives the display back to Flaskborne. Only changes are logged. */
    public static synchronized void set(@Nullable String id) {
        if (!Services.PLATFORM.isClient()) {
            return;
        }
        String next = id == null || id.isBlank() ? null : id;
        String old = modId;
        if (next == null ? old == null : next.equals(old)) {
            return;
        }
        modId = next;
        if (next != null) {
            Constants.LOG.info("The flask display is now provided by {}, Flaskborne's own HUD element is off", next);
        } else {
            Constants.LOG.info("The flask display was given back by {}, Flaskborne's own HUD element is on again", old);
        }
    }
}
