package com.drehverschluss.flaskborne.flask;

import com.drehverschluss.flaskborne.affix.AffixColors;
import com.drehverschluss.flaskborne.affix.AffixComponents;
import com.drehverschluss.flaskborne.affix.AffixComponents.PendingAffix;
import com.drehverschluss.flaskborne.affix.AffixDefinition;
import com.drehverschluss.flaskborne.affix.AffixRolls;
import com.drehverschluss.flaskborne.affix.AffixSlot;
import com.drehverschluss.flaskborne.affix.AffixTexts;
import com.drehverschluss.flaskborne.affix.Affixes;
import com.drehverschluss.flaskborne.affix.ResolvedAffix;
import com.drehverschluss.flaskborne.platform.Services;
import java.util.List;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.core.HolderLookup;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * The one flask item {@code flaskborne:flask}. Everything it is comes from its definition (component
 * {@code flaskborne:flask}). A sip is drunk from the flask slots by key (drink/FlaskDrinking), not by using the item.
 */
public class FlaskItem extends Item {
    private static final String BASE_KEY = "item.flaskborne.flask";
    private static final String UNKNOWN_KEY = "item.flaskborne.flask.unknown";
    /** Extra tooltip lines of the client (key of the slot the flask is in); nothing on a dedicated server. */
    private static BiConsumer<ItemStack, List<Component>> tooltipHook = (stack, lines) -> {};
    /** The player a tooltip is for (client: the local player); null on a dedicated server or without a world. */
    private static Supplier<Player> tooltipPlayer = () -> null;
    /** Client: is the key for the affix details (Ctrl) held? Always false on a dedicated server. */
    private static BooleanSupplier affixDetails = () -> false;
    /**
     * Do names show the affixes? The client asks its config ({@code tooltip.affixesInName}) on the client thread; texts
     * built by a server (also the integrated one) always have them (concept 9.8).
     */
    private static BooleanSupplier affixesInName = () -> true;

    public FlaskItem(Properties properties) {
        super(properties);
    }

    /** Set by the client entry point. */
    public static void setTooltipHook(BiConsumer<ItemStack, List<Component>> hook) {
        tooltipHook = hook;
    }

    /** Set by the client entry point: the player whose maximum the tooltip numbers use. */
    public static void setTooltipPlayer(Supplier<Player> player) {
        tooltipPlayer = player;
    }

    /** Set by the client entry point: the key that shows the affix details in the tooltip (Ctrl). */
    public static void setAffixDetails(BooleanSupplier held) {
        affixDetails = held;
    }

    /** Is the key for the affix details held (templates list what they can give then)? */
    public static boolean affixDetailsShown() {
        return affixDetails.getAsBoolean();
    }

    /** Set by the client entry point: whether names show the affixes (client config, only on the client thread). */
    public static void setAffixesInName(BooleanSupplier inName) {
        affixesInName = inName;
    }

    /** Translation key of a definition's name: {@code flask.<namespace>.<id>} (packs can add their own). */
    public static String nameKey(ResourceKey<FlaskDefinition> key) {
        return "flask." + key.location().getNamespace() + "." + key.location().getPath();
    }

    /**
     * Rarity by definition (phase 6.5). Vanilla calls this at the end of every ItemStack constructor that takes a
     * component map: when a stack is read from a save (old worlds, chests, player data), from the network (both sides)
     * and on every {@code copy()} (taking a crafting result, moving and splitting stacks, menus). The stack is only
     * aligned if the registries of the running game are known (not while a world is being loaded from the title screen).
     */
    @Override
    public void verifyComponentsAfterLoad(ItemStack stack) {
        super.verifyComponentsAfterLoad(stack);
        if (stack.has(FlaskComponents.FLASK)) {
            Flasks.alignRarity(Services.PLATFORM.currentRegistries(), stack);
        }
    }

    /**
     * Rarity by definition for flasks in a player's inventory (server): catches stacks made without a copy, e.g. by
     * {@code /give} with components. Also rolls an affix that is still open ({@link #onCraftedBy} rolls most of them before).
     * Equipped flasks get both by the slot mod's tick (loader module).
     */
    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slotId, boolean isSelected) {
        if (!level.isClientSide()) {
            Flasks.alignRarity(level.registryAccess(), stack);
            AffixRolls.tick(stack, entity);
        }
    }

    /**
     * A player takes the flask out of a table. In the smithing table this is the first thing that happens, right before template
     * and material are used up, so the new affix is there while the flask is still on the cursor and it can go straight back in.
     * Not with a shift-click: the stack is already moved and empty then, and the next {@link #inventoryTick} rolls.
     */
    @Override
    public void onCraftedBy(ItemStack stack, Level level, Player player) {
        super.onCraftedBy(stack, level, player);
        AffixRolls.tick(stack, player);
    }

    @Override
    public Component getName(ItemStack stack) {
        ResourceKey<FlaskDefinition> key = Flasks.key(stack);
        HolderLookup.Provider registries = Services.PLATFORM.currentRegistries();
        if (key == null || Flasks.validDefinition(registries, stack) == null) {
            return Component.translatable(UNKNOWN_KEY);
        }
        return withAffixes(definitionName(key), FlaskStats.of(registries, stack), stack.get(AffixComponents.PENDING_AFFIX));
    }

    /** The name of the definition alone ("Gilded Life Flask"). */
    private static Component definitionName(ResourceKey<FlaskDefinition> key) {
        String nameKey = nameKey(key);
        Language language = Language.getInstance();
        if (language.has(BASE_KEY)) {
            // our language files are loaded (client, or the integrated server in the same game): pick here
            return Component.translatable(language.has(nameKey) ? nameKey : BASE_KEY);
        }
        // dedicated server (vanilla English only): let the client pick, with a plain fallback
        return Component.translatableWithFallback(nameKey, "Flask");
    }

    /**
     * {@code <prefix> <name> <suffix>} with a format per language ({@code item.flaskborne.flask.affixes.prefix},
     * {@code .suffix}, {@code .both}): "Generous Gilded Life Flask of Clean Blood". An affix that is gone or invalid is
     * left out; the client config can switch the affixes off in names. The slot of a roll that is still open shows "???"
     * instead of the affix that goes.
     */
    private static Component withAffixes(Component name, FlaskStats stats, @Nullable PendingAffix pending) {
        Optional<Component> prefix = nameOf(AffixSlot.PREFIX, stats, pending);
        Optional<Component> suffix = nameOf(AffixSlot.SUFFIX, stats, pending);
        if ((prefix.isEmpty() && suffix.isEmpty()) || !affixesInName.getAsBoolean()) {
            return name;
        }
        String format;
        Object[] args;
        if (prefix.isPresent() && suffix.isPresent()) {
            format = "both";
            args = new Object[] {prefix.get(), name, suffix.get()};
        } else if (prefix.isPresent()) {
            format = "prefix";
            args = new Object[] {prefix.get(), name};
        } else {
            format = "suffix";
            args = new Object[] {name, suffix.get()};
        }
        String key = BASE_KEY + ".affixes." + format;
        return AffixTexts.ownLanguage() ? Component.translatable(key, args)
                : Component.translatableWithFallback(key, format.equals("both") ? "%s %s %s" : "%s %s", args);
    }

    private static Optional<Component> nameOf(AffixSlot slot, FlaskStats stats, @Nullable PendingAffix pending) {
        return pending != null && pending.slot() == slot ? Optional.of(Component.literal("???"))
                : stats.working(slot).map(ResolvedAffix::name);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        HolderLookup.Provider registries = context.registries();
        if (registries == null) {
            registries = Services.PLATFORM.currentRegistries();
        }
        ResourceKey<FlaskDefinition> key = Flasks.key(stack);
        FlaskDefinition def = Flasks.validDefinition(registries, stack);
        if (key == null) {
            // red: the flask does nothing, the player should see that at once (phase 6.5)
            lines.add(Component.translatable("tooltip.flaskborne.no_definition").withStyle(ChatFormatting.RED));
            return;
        }
        if (def == null) {
            lines.add(Component.translatable("tooltip.flaskborne.unknown", key.location().toString())
                    .withStyle(ChatFormatting.RED));
            return;
        }
        int quality = Flasks.quality(stack);
        // the numbers with quality and prefixes (P1 to P5); P6, P7 and P8 only in their affix line
        PendingAffix pending = stack.get(AffixComponents.PENDING_AFFIX);
        if (pending != null) {
            // the affix that goes with the open roll does not count any more in what the player reads
            stack = stack.copy();
            Flasks.changeKeepingCharges(registries, stack, s -> Affixes.set(s, pending.slot(), Optional.empty()));
        }
        FlaskStats stats = FlaskStats.of(registries, stack);
        lines.add(effectLine(stats, tooltipPlayer.get()).withStyle(ChatFormatting.BLUE));
        lines.add(Component.translatable("tooltip.flaskborne.charges", Flasks.charges(stack, stats),
                stats.maxCharges(), stats.chargesPerUse()).withStyle(ChatFormatting.GRAY));
        appendAffixes(stats, pending, registries, lines);
        if (quality > 0) {
            lines.add(Component.translatable("tooltip.flaskborne.quality", quality).withStyle(ChatFormatting.GRAY));
        }
        lines.add(Component.translatable("tooltip.flaskborne.tier", def.tier()).withStyle(ChatFormatting.GRAY));
        Language language = Language.getInstance();
        if (language.has(BASE_KEY) && !language.has(nameKey(key))) {
            // no name for this definition: show which one it is
            lines.add(Component.translatable("tooltip.flaskborne.id", key.location().toString())
                    .withStyle(ChatFormatting.DARK_GRAY));
        }
        tooltipHook.accept(stack, lines);
    }

    /**
     * One line per affix with its effect in the affix color (concept 9.8: no "Prefix:" in front, name and Ctrl view say
     * which is which), prefix first. With Ctrl held a grey line below each: "Prefix: Generous (10–20)". An affix that is
     * gone or invalid, or that does not fit the flask: a red line (it does nothing). A slot whose roll is still open says so
     * instead of its old affix. The outer keys are fixed, so Statscope's line rules can find the lines.
     */
    private static void appendAffixes(FlaskStats stats, @Nullable PendingAffix pending,
                                      @Nullable HolderLookup.Provider registries, List<Component> lines) {
        boolean details = affixDetails.getAsBoolean();
        for (AffixSlot slot : AffixSlot.values()) {
            if (pending != null && pending.slot() == slot) {
                lines.add(pendingLine(pending, registries));
                continue;
            }
            ResolvedAffix affix = (slot == AffixSlot.PREFIX ? stats.prefix() : stats.suffix()).orElse(null);
            if (affix == null) {
                continue;
            }
            if (!affix.valid()) {
                lines.add(affix.problemLine());
                continue;
            }
            if (stats.definition() != null && !affix.worksOn(stats.definition())) {
                // does not fit this flask (applies_to, e.g. after a pack changed the definition): no effect (phase 10)
                lines.add(affix.misfitLine(stats.definition()));
                continue;
            }
            lines.add(Component.translatable("tooltip.flaskborne.affix.effect", affix.description(registries))
                    .withColor(affix.color()));
            if (details) {
                Component range = affix.range();
                String key = "tooltip.flaskborne.affix.detail." + affix.slot().getSerializedName();
                lines.add((range == null ? Component.translatable(key, affix.name())
                        : Component.translatable(key + ".range", affix.name(), range)).withStyle(ChatFormatting.GRAY));
            }
        }
    }

    /**
     * "Random prefix, rolled when you take it out" in the color of the slot; with a fixed affix its effect and range
     * instead ("+10–20% amount recovered, rolled when you take it out").
     */
    private static Component pendingLine(PendingAffix pending, @Nullable HolderLookup.Provider registries) {
        AffixDefinition fixed = pending.affix().flatMap(k -> Affixes.lookup(registries, k)).filter(AffixDefinition::isValid).orElse(null);
        if (fixed != null) {
            ResolvedAffix affix = new ResolvedAffix(pending.slot(), pending.affix().get(), fixed, null);
            return Component.translatable("tooltip.flaskborne.affix.pending.fixed", affix.description(registries))
                    .withColor(affix.color());
        }
        return Component.translatable("tooltip.flaskborne.affix.pending." + pending.slot().getSerializedName())
                .withColor(AffixColors.slotColor(pending.slot()));
    }

    /**
     * "Restores 25% of max Life (5) over 5 s", "Restores 6 Life instantly", "Restores 8 + 10% of max Mana instantly" or
     * both parts in one line. Every number comes from {@link FlaskStats}: quality and the prefixes that change amount,
     * duration and instant share (P1, P2, P3). The number in brackets is the amount for {@code player} right now; without a
     * player or without a known maximum (mana of another player) only the share.
     */
    public static MutableComponent effectLine(FlaskStats stats, @Nullable Player player) {
        FlaskDefinition def = stats.definition();
        if (def == null) {
            return Component.empty();
        }
        FlaskEffect effect = FlaskEffects.get(def.effect());
        float share = stats.instantShare();
        // double: 67 ticks are 3.35 s and show as 3.4 (3.35f would round down)
        String seconds = format(stats.durationTicks() / 20.0);
        if (stats.instant()) {
            return Component.translatable("tooltip.flaskborne.restore.instant", amountText(stats, player, effect, 1));
        }
        if (share <= 0) {
            return Component.translatable("tooltip.flaskborne.restore.over_time", amountText(stats, player, effect, 1),
                    seconds);
        }
        return Component.translatable("tooltip.flaskborne.restore.mixed", amountText(stats, player, effect, share),
                amountText(stats, player, effect, 1 - share), seconds);
    }

    /**
     * One amount of the effect line, {@code part} of a whole sip: "6 Life", "25% of max Life (5)", "25% of max Mana"
     * (maximum unknown) or "8 + 25% of max Life (13)".
     */
    static Component amountText(FlaskStats stats, @Nullable Player player, @Nullable FlaskEffect effect, double part) {
        FlaskDefinition def = stats.definition();
        double factor = stats.amountFactor() * part;
        Component name = effect != null ? effect.displayName() : Component.literal(def.effect().toString());
        double fixed = def.amount() * factor;
        if (!(def.amountPercent() > 0)) {
            return Component.translatable("tooltip.flaskborne.amount.fixed", format(fixed), name);
        }
        Component maxName = effect != null ? effect.maxName() : Component.literal("max " + def.effect());
        String percent = format(def.amountPercent() * 100 * factor);
        double maximum = player == null ? Double.NaN : Flasks.maximum(def, player);
        boolean known = maximum > 0 && effect != null;
        boolean withFixed = def.amount() > 0;
        if (!known) {
            return withFixed
                    ? Component.translatable("tooltip.flaskborne.amount.both", format(fixed), percent, maxName)
                    : Component.translatable("tooltip.flaskborne.amount.percent", percent, maxName);
        }
        String total = format(stats.amount(maximum) * part * effect.maximum().displayFactor());
        return withFixed
                ? Component.translatable("tooltip.flaskborne.amount.both_value", format(fixed), percent, maxName, total)
                : Component.translatable("tooltip.flaskborne.amount.percent_value", percent, maxName, total);
    }

    /**
     * Whole numbers without ".0", otherwise one decimal; the decimal separator comes from the language file
     * ({@code flaskborne.format.decimal_separator}, "," in German).
     */
    public static String format(double value) {
        long tenths = Math.round(value * 10.0);
        if (tenths % 10 == 0) {
            return Long.toString(tenths / 10);
        }
        String separator = Language.getInstance().getOrDefault("flaskborne.format.decimal_separator", ".");
        String sign = tenths < 0 ? "-" : "";
        long abs = Math.abs(tenths);
        return sign + (abs / 10) + separator + (abs % 10);
    }
}
