package com.drehverschluss.flaskborne.config;

import com.drehverschluss.flaskborne.Constants;
import com.drehverschluss.flaskborne.hud.HudAnchor;
import java.util.ArrayList;
import java.util.List;

/**
 * Client config of Flaskborne ({@code config/flaskborne/client.json}): the flask HUD, the display effect icon, the
 * "empty" sound, the affixes in flask names and the two affix colors. Read when the client starts; the config screen and the layout editor change the values at once
 * ({@link #preview}) and write the file when they close ({@link #save}). Same file rules as {@code server.json}.
 */
public final class FlaskborneClientConfig {
    public static final String HUD = "hud";
    public static final ConfigKey.Bool ENABLED = new ConfigKey.Bool(HUD, "enabled", true,
            "true: Flaskborne shows the flask slots in the HUD. false: nothing (another mod may show them through the API).");
    public static final ConfigKey.Choice<HudAnchor> ANCHOR = new ConfigKey.Choice<>(HUD, "anchor", HudAnchor.BOTTOM_LEFT,
            "Screen corner, edge or center the position is measured from (set it with \"Edit layout\" in the mod list).");
    public static final ConfigKey.Int OFFSET_X = new ConfigKey.Int(HUD, "offsetX", 2, -10000, 10000,
            "Distance from the anchor to the right in GUI pixels (negative: to the left). The element never leaves the screen.")
            .slider(-500, 500);
    public static final ConfigKey.Int OFFSET_Y = new ConfigKey.Int(HUD, "offsetY", 0, -10000, 10000,
            "Distance from the anchor downwards in GUI pixels (negative: upwards).")
            .slider(-300, 300);
    public static final ConfigKey.Choice<FrameStyle> FRAME_STYLE = new ConfigKey.Choice<>(HUD, "frameStyle", FrameStyle.HUDSCOPE,
            "Frame of a slot: HUDSCOPE = socket in the style of Hudscope, VANILLA = one cell of the hotbar (follows resource packs).");
    public static final ConfigKey.Choice<ChargeStyle> CHARGE_STYLE = new ConfigKey.Choice<>(HUD, "chargeStyle", ChargeStyle.FILL,
            "Charges: FILL = the empty part of the flask is grey, COUNT = number of sips bottom right, BAR = bar at the right edge",
            "with a mark at one sip, NONE = nothing. A flask that cannot be drunk is grey in every style.");
    public static final ConfigKey.Choice<DurationStyle> DURATION_STYLE = new ConfigKey.Choice<>(HUD, "durationStyle", DurationStyle.BAR,
            "Remaining time of a running effect over time: BAR = bar at the bottom of the slot, TEXT = time below the slot,",
            "NONE = nothing.");
    public static final ConfigKey.Bool KEY_HINT = new ConfigKey.Bool(HUD, "keyHint", true,
            "true: the key of a slot in short form above it (slots 1 to 5, only if the key is bound).");
    public static final ConfigKey.Bool HIDE_WITHOUT_FLASK = new ConfigKey.Bool(HUD, "hideWithoutFlask", false,
            "true: no slots in the HUD while no flask is equipped.");

    public static final String EFFECT = "effect";
    public static final ConfigKey.Bool SHOW_ICON = new ConfigKey.Bool(EFFECT, "showIcon", true,
            "true: the status effect of a running flask (Life Recovery, Mana Recovery) shows its icon in the HUD and the",
            "inventory. false: hidden (the server decides whether the effect is set at all: display.mobEffect in server.json).");

    public static final String SOUND = "sound";
    public static final ConfigKey.Bool EMPTY_SLOT = new ConfigKey.Bool(SOUND, "emptySlot", true,
            "true: a dull sound when a key finds no flask, too few charges or an unknown flask.");

    public static final String TOOLTIP = "tooltip";
    public static final ConfigKey.Bool AFFIXES_IN_NAME = new ConfigKey.Bool(TOOLTIP, "affixesInName", true,
            "true: the name of a flask shows its affixes (\"Generous Gilded Life Flask of Clean Blood\"). false: only the",
            "flask's own name; the affixes stay in the tooltip. Only this client; a name set in an anvil always stays.");
    /** Default color of all prefixes (gold, concept 9.1). */
    public static final int DEFAULT_PREFIX_COLOR = 0xE8B04A;
    /** Default color of all suffixes (turquoise, concept 9.1). */
    public static final int DEFAULT_SUFFIX_COLOR = 0x48D1C4;
    public static final ConfigKey.Color PREFIX_COLOR = new ConfigKey.Color(TOOLTIP, "prefixColor", DEFAULT_PREFIX_COLOR,
            "Color of all prefixes: their tooltip lines on flasks, the \"Prefix\" line and the icon of prefix templates.",
            "An affix file of a data pack can set a color of its own (\"color\"), which then wins.");
    public static final ConfigKey.Color SUFFIX_COLOR = new ConfigKey.Color(TOOLTIP, "suffixColor", DEFAULT_SUFFIX_COLOR,
            "Color of all suffixes: their tooltip lines on flasks, the \"Suffix\" line and the icon of suffix templates.",
            "An affix file of a data pack can set a color of its own (\"color\"), which then wins.");

    public static final ConfigSpec SPEC = new ConfigSpec("client",
            List.of("Flaskborne - client settings. Read when the game starts; the settings screen (mod list, Flaskborne, Config)",
                    "changes them at once and writes this file when it closes.",
                    "Values that are not valid (wrong type, out of range) fall back to their default; the old file is kept as",
                    "client.json.bak. Missing keys are added with their default, unknown keys are removed."),
            List.of(new ConfigSpec.Section(HUD, "The flask slots in the HUD."),
                    new ConfigSpec.Section(EFFECT, "The status effect of a running flask."),
                    new ConfigSpec.Section(SOUND, "Sounds."),
                    new ConfigSpec.Section(TOOLTIP, "Names and tooltips of flasks, colors of the affixes.")),
            List.of(ENABLED, ANCHOR, OFFSET_X, OFFSET_Y, FRAME_STYLE, CHARGE_STYLE, DURATION_STYLE, KEY_HINT, HIDE_WITHOUT_FLASK,
                    SHOW_ICON, EMPTY_SLOT, AFFIXES_IN_NAME, PREFIX_COLOR, SUFFIX_COLOR));

    private static final JsonConfigFile FILE = new JsonConfigFile(SPEC);
    private static final List<Runnable> CHANGE_LISTENERS = new ArrayList<>();

    private static volatile ConfigValues values = ConfigValues.defaults(SPEC);
    /** The values as they are in the file. */
    private static volatile ConfigValues inFile = values;
    private static volatile int loads;

    private FlaskborneClientConfig() {}

    public static <T> T get(ConfigKey<T> key) {
        return values.get(key);
    }

    public static boolean enabled() {
        return values.get(ENABLED);
    }

    public static HudAnchor anchor() {
        return values.get(ANCHOR);
    }

    public static int offsetX() {
        return values.get(OFFSET_X);
    }

    public static int offsetY() {
        return values.get(OFFSET_Y);
    }

    public static FrameStyle frameStyle() {
        return values.get(FRAME_STYLE);
    }

    public static ChargeStyle chargeStyle() {
        return values.get(CHARGE_STYLE);
    }

    public static DurationStyle durationStyle() {
        return values.get(DURATION_STYLE);
    }

    public static boolean keyHint() {
        return values.get(KEY_HINT);
    }

    public static boolean hideWithoutFlask() {
        return values.get(HIDE_WITHOUT_FLASK);
    }

    public static boolean showIcon() {
        return values.get(SHOW_ICON);
    }

    public static boolean emptySlotSound() {
        return values.get(EMPTY_SLOT);
    }

    public static boolean affixesInName() {
        return values.get(AFFIXES_IN_NAME);
    }

    /** RGB color of all prefixes (affix files may set their own). */
    public static int prefixColor() {
        return values.get(PREFIX_COLOR);
    }

    /** RGB color of all suffixes (affix files may set their own). */
    public static int suffixColor() {
        return values.get(SUFFIX_COLOR);
    }

    /** All values in effect. */
    public static ConfigValues values() {
        return values;
    }

    /** How often the file was read. */
    public static int loads() {
        return loads;
    }

    /** Called whenever the values in effect may have changed (also for previews that are not saved yet). */
    public static synchronized void onChange(Runnable listener) {
        CHANGE_LISTENERS.add(listener);
    }

    /** Config screen and layout editor: use these values at once, without writing the file. */
    public static synchronized void preview(ConfigValues next) {
        values = next;
        CHANGE_LISTENERS.forEach(Runnable::run);
    }

    /** Layout editor: the new position at once (written with {@link #save}). */
    public static void previewLayout(HudAnchor anchor, int offsetX, int offsetY) {
        preview(values.with(ANCHOR, anchor).with(OFFSET_X, clamp(OFFSET_X, offsetX)).with(OFFSET_Y, clamp(OFFSET_Y, offsetY)));
    }

    private static int clamp(ConfigKey.Int key, int value) {
        return Math.max(key.min(), Math.min(key.max(), value));
    }

    /**
     * Writes the values in effect if they differ from the file.
     *
     * @return false: the file could not be written, the values stay in effect until the game is closed
     */
    public static synchronized boolean save() {
        List<String> changes = values.changesFrom(inFile);
        if (changes.isEmpty()) {
            return true;
        }
        if (!FILE.save(values)) {
            return false;
        }
        inFile = values;
        Constants.LOG.info("Flaskborne config {}: saved, changed: {}", SPEC.displayPath(), String.join(", ", changes));
        return true;
    }

    /** Reads the file (client start) and logs what differs from the defaults. */
    public static synchronized JsonConfigFile.Result load() {
        JsonConfigFile.Result result = FILE.load();
        values = result.values();
        inFile = values;
        List<String> changes = values.changesFrom(ConfigValues.defaults(SPEC));
        Constants.LOG.info("Flaskborne config {}: loaded, {}", SPEC.displayPath(),
                changes.isEmpty() ? "all defaults" : "differs from the defaults: " + String.join(", ", changes));
        loads++;
        CHANGE_LISTENERS.forEach(Runnable::run);
        return result;
    }
}
