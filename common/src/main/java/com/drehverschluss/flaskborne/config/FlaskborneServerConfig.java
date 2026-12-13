package com.drehverschluss.flaskborne.config;

import com.drehverschluss.flaskborne.Constants;
import java.util.List;

/**
 * Server config of Flaskborne ({@code config/flaskborne/server.json}): the keys with their defaults and comments and the
 * values in effect. Read when the server starts (also the integrated server of a single player world) and again with
 * {@code /flaskborne reload}. On a dedicated server the server's file counts; a client only gets the one value it needs
 * for its own slot checks ({@link #onePerEffect(boolean)}, sent by the server).
 * <p>
 * Every value is read where it is used, so a reload takes effect at once (also the drop rule on death).
 */
public final class FlaskborneServerConfig {
    public static final String CHARGES = "charges";
    public static final ConfigKey.Int PER_KILL = new ConfigKey.Int(CHARGES, "perKill", 2, 0, 10000,
            "Charges every equipped flask gets when its wearer kills a monster.");
    public static final ConfigKey.Int PER_MINIBOSS_KILL = new ConfigKey.Int(CHARGES, "perMinibossKill", 15, 0, 10000,
            "Charges for killing a miniboss (entity type tag flaskborne:minibosses).");
    public static final ConfigKey.Int PER_ANIMAL_KILL = new ConfigKey.Int(CHARGES, "perAnimalKill", 1, 0, 10000,
            "Charges for killing an animal without an owner (pig, cow, chicken ... and entity type tag flaskborne:animals).",
            "An animal that is also a monster (hoglin) gives perKill. Counts into maxPerSecondFromKills. 0 = animals give nothing.");
    public static final ConfigKey.Int PER_BOSS_KILL = new ConfigKey.Int(CHARGES, "perBossKill", 30, 0, 10000,
            "Charges for killing a boss (entity type tag flaskborne:bosses; a type in both tags counts as a boss).");
    public static final ConfigKey.Int PER_BOSS_HIT = new ConfigKey.Int(CHARGES, "perBossHit", 2, 0, 10000,
            "Charges for a hit on a boss that deals damage (after armor and damage caps).");
    public static final ConfigKey.Int BOSS_HIT_COOLDOWN_TICKS = new ConfigKey.Int(CHARGES, "bossHitCooldownTicks", 40, 0, 72000,
            "Boss hits give charges at most once per this many ticks per player, over all bosses together (20 ticks = 1 s).");
    public static final ConfigKey.Int MAX_PER_SECOND_FROM_KILLS = new ConfigKey.Int(CHARGES, "maxPerSecondFromKills", 10, 0, 10000,
            "Most charges per player and second from normal kills of monsters and animals (an area spell can kill many at once).",
            "Kills of bosses and minibosses do not count and are never capped. 0 = no cap.");
    public static final ConfigKey.Bool FAKE_PLAYERS = new ConfigKey.Bool(CHARGES, "fakePlayers", false,
            "true: kills and hits of fake players (Create deployers, MineColonies citizens, mob farms) also give charges.");
    public static final ConfigKey.Bool MARKERS = new ConfigKey.Bool(CHARGES, "markers", true,
            "true: bosses of mods that have no entity type of their own count as bosses or minibosses for the charges:",
            "Apotheosis invaders and Brutal Bosses as bosses (perBossKill, perBossHit), Apotheosis elites as minibosses",
            "(only if those mods are installed). false: they count like the mob they are (e.g. a normal skeleton).");

    public static final String FLASKS = "flasks";
    public static final ConfigKey.Bool REFILL_ON_RESPAWN = new ConfigKey.Bool(FLASKS, "refillOnRespawn", true,
            "true: all equipped flasks are full after a respawn (not after leaving the End, that is no death).");
    public static final ConfigKey.Bool KEEP_ON_DEATH = new ConfigKey.Bool(FLASKS, "keepOnDeath", true,
            "true: flasks stay in their slots on death. false: the slot mod decides (Curios/Accessories rules and game rules",
            "such as keepInventory or accessories.keepAccessoryInventory).");
    public static final ConfigKey.Bool ONE_PER_EFFECT = new ConfigKey.Bool(FLASKS, "onePerEffect", false,
            "true: a player cannot equip two flasks with the same effect (e.g. two life flasks). If two are equipped already,",
            "only the one in the lower slot works.");

    public static final String RECOVERY = "recovery";
    public static final ConfigKey.Int STEP_TICKS = new ConfigKey.Int(RECOVERY, "stepTicks", 5, 1, 200,
            "Effects over time give their amount every this many ticks (every mana step is one event and one packet).");
    public static final ConfigKey.Int MAX_ENTRIES = new ConfigKey.Int(RECOVERY, "maxEntries", 32, 1, 1024,
            "Most running sips over time per player. A sip beyond it gives the rest of the oldest one at once and ends it.");

    public static final String DRINK = "drink";
    public static final ConfigKey.Int PARTICLES = new ConfigKey.Int(DRINK, "particles", 6, 0, 100,
            "Particles of one sip in the color of the effect, seen by everyone around. 0 = none.");

    public static final String AFFIXES = "affixes";
    public static final ConfigKey.Int INSTANT_WINDOW_TICKS = new ConfigKey.Int(AFFIXES, "instantWindowTicks", 100, 1, 1200,
            "Length of the effect window of a suffix after a sip that is instant as a whole (a vial, or a flask whose sip",
            "the Desperate prefix made instant), in ticks (20 ticks = 1 s). A sip over time opens the window for the",
            "duration of its part over time.");

    public static final String DISPLAY = "display";
    public static final ConfigKey.Bool MOB_EFFECT = new ConfigKey.Bool(DISPLAY, "mobEffect", true,
            "true: while an effect over time runs, the player has a status effect without any effect of its own",
            "(flaskborne:life_recovery, flaskborne:mana_recovery), so HUD mods and the vanilla HUD show it. false: never set,",
            "for packs where mods react to every status effect. Players hide only the icon with effect.showIcon in client.json.");

    public static final ConfigSpec SPEC = new ConfigSpec("server",
            List.of("Flaskborne - server settings. Read when the server (or a single player world) starts and again with",
                    "/flaskborne reload (permission level 2). On a dedicated server only the server's file counts.",
                    "Values that are not valid (wrong type, out of range) fall back to their default; the old file is kept as",
                    "server.json.bak. Missing keys are added with their default, unknown keys are removed.",
                    "Which monsters count, and which are bosses or minibosses, comes from entity type tags in data packs:",
                    "flaskborne:grants_charges, flaskborne:no_charges, flaskborne:bosses, flaskborne:minibosses, flaskborne:animals;",
                    "the charges of single mob types from the data map flaskborne:kill_charges."),
            List.of(new ConfigSpec.Section(CHARGES, "How flasks get their charges back. Only equipped flasks get charges."),
                    new ConfigSpec.Section(FLASKS, "Flasks on death and respawn, and equipping."),
                    new ConfigSpec.Section(RECOVERY, "Effects over time (the part of a sip that is not instant)."),
                    new ConfigSpec.Section(DRINK, "Drinking."),
                    new ConfigSpec.Section(AFFIXES, "Affixes of the flasks."),
                    new ConfigSpec.Section(DISPLAY, "What other players and mods can see of a running flask.")),
            List.of(PER_KILL, PER_ANIMAL_KILL, PER_MINIBOSS_KILL, PER_BOSS_KILL, PER_BOSS_HIT, BOSS_HIT_COOLDOWN_TICKS,
                    MAX_PER_SECOND_FROM_KILLS, FAKE_PLAYERS, MARKERS, REFILL_ON_RESPAWN, KEEP_ON_DEATH, ONE_PER_EFFECT,
                    STEP_TICKS, MAX_ENTRIES, PARTICLES, INSTANT_WINDOW_TICKS, MOB_EFFECT));

    private static final JsonConfigFile FILE = new JsonConfigFile(SPEC);

    private static volatile ConfigValues values = ConfigValues.defaults(SPEC);
    private static volatile int loads;
    /** onePerEffect as the server sent it, for the slot checks on a client; false until the server tells otherwise. */
    private static volatile boolean clientOnePerEffect;

    private FlaskborneServerConfig() {}

    public static int perKill() {
        return values.get(PER_KILL);
    }

    public static int perAnimalKill() {
        return values.get(PER_ANIMAL_KILL);
    }

    public static int perMinibossKill() {
        return values.get(PER_MINIBOSS_KILL);
    }

    public static int perBossKill() {
        return values.get(PER_BOSS_KILL);
    }

    public static int perBossHit() {
        return values.get(PER_BOSS_HIT);
    }

    public static int bossHitCooldownTicks() {
        return values.get(BOSS_HIT_COOLDOWN_TICKS);
    }

    public static int maxPerSecondFromKills() {
        return values.get(MAX_PER_SECOND_FROM_KILLS);
    }

    public static boolean fakePlayers() {
        return values.get(FAKE_PLAYERS);
    }

    public static boolean markers() {
        return values.get(MARKERS);
    }

    public static boolean refillOnRespawn() {
        return values.get(REFILL_ON_RESPAWN);
    }

    public static boolean keepOnDeath() {
        return values.get(KEEP_ON_DEATH);
    }

    /**
     * "At most one flask per effect".
     *
     * @param clientSide true on a client: the value the server sent (the client's own file is not read for this)
     */
    public static boolean onePerEffect(boolean clientSide) {
        return clientSide ? clientOnePerEffect : values.get(ONE_PER_EFFECT);
    }

    public static int stepTicks() {
        return values.get(STEP_TICKS);
    }

    public static int maxEntries() {
        return values.get(MAX_ENTRIES);
    }

    public static int particles() {
        return values.get(PARTICLES);
    }

    public static int instantWindowTicks() {
        return values.get(INSTANT_WINDOW_TICKS);
    }

    public static boolean mobEffect() {
        return values.get(MOB_EFFECT);
    }

    /** All values in effect. */
    public static ConfigValues values() {
        return values;
    }

    /** Client: the server's onePerEffect (on joining and after every reload); false again on logout. */
    public static void setClientOnePerEffect(boolean value) {
        clientOnePerEffect = value;
    }

    /**
     * Reads the file (server start, {@code /flaskborne reload}) and logs what changed.
     *
     * @return what happened, for the message of the command
     */
    public static synchronized JsonConfigFile.Result load() {
        ConfigValues before = values;
        JsonConfigFile.Result result = FILE.load();
        values = result.values();
        if (loads > 0) {
            List<String> changes = values.changesFrom(before);
            Constants.LOG.info("Flaskborne config {}: reloaded, {}", SPEC.displayPath(),
                    changes.isEmpty() ? "nothing changed" : "changed: " + String.join(", ", changes));
        } else {
            List<String> changes = values.changesFrom(ConfigValues.defaults(SPEC));
            Constants.LOG.info("Flaskborne config {}: loaded, {}", SPEC.displayPath(),
                    changes.isEmpty() ? "all defaults" : "differs from the defaults: " + String.join(", ", changes));
        }
        loads++;
        return result;
    }

    /** The changes of the last {@link #load} against the values before, for the command. */
    public static List<String> changesFrom(ConfigValues before) {
        return values.changesFrom(before);
    }
}
