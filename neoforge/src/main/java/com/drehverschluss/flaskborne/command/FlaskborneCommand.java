package com.drehverschluss.flaskborne.command;

import com.drehverschluss.flaskborne.affix.AffixComponents;
import com.drehverschluss.flaskborne.affix.AffixDefinition;
import com.drehverschluss.flaskborne.affix.AffixSlot;
import com.drehverschluss.flaskborne.affix.AffixTemplates;
import com.drehverschluss.flaskborne.affix.AffixTexts;
import com.drehverschluss.flaskborne.affix.Affixes;
import com.drehverschluss.flaskborne.config.ConfigValues;
import com.drehverschluss.flaskborne.config.FlaskborneServerConfig;
import com.drehverschluss.flaskborne.config.JsonConfigFile;
import com.drehverschluss.flaskborne.event.FlaskServerEvents;
import com.drehverschluss.flaskborne.flask.FlaskDefinition;
import com.drehverschluss.flaskborne.flask.FlaskStats;
import com.drehverschluss.flaskborne.flask.Flasks;
import com.drehverschluss.flaskborne.platform.Services;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/**
 * Admin command (permission level 2):
 * <ul>
 *   <li>{@code /flaskborne fill [<targets>]} - every equipped flask full</li>
 *   <li>{@code /flaskborne charges <targets> <slot> <value>} - charges of one slot (slot from 1, value kept in range)</li>
 *   <li>{@code /flaskborne info [<target>]} - slots with definition, charges, quality</li>
 *   <li>{@code /flaskborne reload} - reads {@code config/flaskborne/server.json} again</li>
 *   <li>{@code /flaskborne affix set <prefix|suffix> <affix> [<roll>]} - affix on the flask in the main hand (checks slot
 *       and {@code applies_to}; without a roll a random one). The charges stay, clamped to a new highest number</li>
 *   <li>{@code /flaskborne affix clear [<prefix|suffix>]} - removes affixes from the flask in the main hand</li>
 *   <li>{@code /flaskborne template <prefix|suffix> [<count>] [<targets>]} - gives random templates</li>
 *   <li>{@code /flaskborne template <affix> [<roll>] [<targets>]} - gives a template with a fixed affix (without a roll only
 *       the value is drawn after smithing)</li>
 * </ul>
 * Charges are changed on the stack in the slot, so the slot mod syncs them to the client.
 */
public final class FlaskborneCommand {
    /** Most templates one command gives: 16 full stacks. */
    private static final int MAX_TEMPLATES = 256;

    private FlaskborneCommand() {}

    public static void register() {
        NeoForge.EVENT_BUS.addListener(RegisterCommandsEvent.class, e -> register(e.getDispatcher()));
    }

    static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("flaskborne")
                .requires(s -> s.hasPermission(2))
                .then(Commands.literal("fill")
                        .executes(c -> fill(c, List.of(c.getSource().getPlayerOrException())))
                        .then(Commands.argument("targets", EntityArgument.players())
                                .executes(c -> fill(c, EntityArgument.getPlayers(c, "targets")))))
                .then(Commands.literal("charges")
                        .then(Commands.argument("targets", EntityArgument.players())
                                .then(Commands.argument("slot", IntegerArgumentType.integer(1))
                                        .then(Commands.argument("value", IntegerArgumentType.integer(0))
                                                .executes(c -> charges(c, EntityArgument.getPlayers(c, "targets"),
                                                        IntegerArgumentType.getInteger(c, "slot"),
                                                        IntegerArgumentType.getInteger(c, "value")))))))
                .then(Commands.literal("reload")
                        .executes(FlaskborneCommand::reload))
                .then(Commands.literal("info")
                        .executes(c -> info(c, c.getSource().getPlayerOrException()))
                        .then(Commands.argument("target", EntityArgument.player())
                                .executes(c -> info(c, EntityArgument.getPlayer(c, "target")))))
                .then(affixCommand())
                .then(templateCommand()));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> templateCommand() {
        LiteralArgumentBuilder<CommandSourceStack> template = Commands.literal("template");
        for (AffixSlot slot : AffixSlot.values()) {
            template.then(Commands.literal(slot.getSerializedName())
                    .executes(c -> randomTemplate(c, slot, 1, List.of(c.getSource().getPlayerOrException())))
                    .then(Commands.argument("count", IntegerArgumentType.integer(1, MAX_TEMPLATES))
                            .executes(c -> randomTemplate(c, slot, IntegerArgumentType.getInteger(c, "count"),
                                    List.of(c.getSource().getPlayerOrException())))
                            .then(Commands.argument("targets", EntityArgument.players())
                                    .executes(c -> randomTemplate(c, slot, IntegerArgumentType.getInteger(c, "count"),
                                            EntityArgument.getPlayers(c, "targets"))))));
        }
        return template.then(Commands.argument("affix", ResourceLocationArgument.id()).suggests(affixes(null))
                .executes(c -> template(c, null, List.of(c.getSource().getPlayerOrException())))
                .then(Commands.argument("roll", FloatArgumentType.floatArg(0, 1))
                        .executes(c -> template(c, FloatArgumentType.getFloat(c, "roll"),
                                List.of(c.getSource().getPlayerOrException())))
                        .then(Commands.argument("targets", EntityArgument.players())
                                .executes(c -> template(c, FloatArgumentType.getFloat(c, "roll"),
                                        EntityArgument.getPlayers(c, "targets"))))));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> affixCommand() {
        LiteralArgumentBuilder<CommandSourceStack> set = Commands.literal("set");
        LiteralArgumentBuilder<CommandSourceStack> clear = Commands.literal("clear")
                .executes(c -> clearAffix(c, null));
        for (AffixSlot slot : AffixSlot.values()) {
            set.then(Commands.literal(slot.getSerializedName())
                    .then(Commands.argument("affix", ResourceLocationArgument.id()).suggests(affixes(slot))
                            .executes(c -> setAffix(c, slot, null))
                            .then(Commands.argument("roll", FloatArgumentType.floatArg(0, 1))
                                    .executes(c -> setAffix(c, slot, FloatArgumentType.getFloat(c, "roll"))))));
            clear.then(Commands.literal(slot.getSerializedName()).executes(c -> clearAffix(c, slot)));
        }
        return Commands.literal("affix").then(set).then(clear);
    }

    /** Affix ids of the registry (of one slot, or all for null). */
    private static SuggestionProvider<CommandSourceStack> affixes(AffixSlot slot) {
        return (c, builder) -> SharedSuggestionProvider.suggestResource(Affixes.all(c.getSource().registryAccess()).stream()
                .filter(h -> slot == null || h.value().slot() == slot)
                .map(h -> h.key().location()), builder);
    }

    /** The affix named in the command, with a message if it is gone or invalid. */
    private static Holder.Reference<AffixDefinition> affixArgument(CommandContext<CommandSourceStack> c) {
        ResourceLocation id = ResourceLocationArgument.getId(c, "affix");
        Optional<Holder.Reference<AffixDefinition>> holder = c.getSource().registryAccess()
                .lookup(AffixComponents.REGISTRY).flatMap(r -> r.get(Affixes.key(id)));
        if (holder.isEmpty()) {
            c.getSource().sendFailure(Component.translatable("commands.flaskborne.affix.unknown", id.toString()));
            return null;
        }
        if (!holder.get().value().isValid()) {
            c.getSource().sendFailure(Component.translatable("commands.flaskborne.affix.invalid", id.toString()));
            return null;
        }
        return holder.get();
    }

    private static int setAffix(CommandContext<CommandSourceStack> c, AffixSlot slot, Float roll) throws CommandSyntaxException {
        ServerPlayer player = c.getSource().getPlayerOrException();
        ItemStack stack = player.getMainHandItem();
        if (!Flasks.isFlask(stack)) {
            c.getSource().sendFailure(Component.translatable("commands.flaskborne.affix.no_flask"));
            return 0;
        }
        FlaskDefinition def = Flasks.validDefinition(player.registryAccess(), stack);
        if (def == null) {
            c.getSource().sendFailure(Component.translatable("commands.flaskborne.affix.unknown_flask", keyText(stack)));
            return 0;
        }
        Holder.Reference<AffixDefinition> affix = affixArgument(c);
        if (affix == null) {
            return 0;
        }
        Component name = AffixTexts.name(affix.key(), affix.value().slot());
        if (affix.value().slot() != slot) {
            c.getSource().sendFailure(Component.translatable("commands.flaskborne.affix.wrong_slot", name,
                    Component.translatable("flaskborne.affix_slot." + affix.value().slot().getSerializedName()),
                    Component.translatable("flaskborne.affix_slot." + slot.getSerializedName())));
            return 0;
        }
        // the same check as the smithing recipe (flaskborne:flask_affix)
        Component misfit = Affixes.whyNot(affix.key(), affix.value(), def);
        if (misfit != null) {
            c.getSource().sendFailure(Component.translatable("commands.flaskborne.affix.misfit", name, misfit));
            return 0;
        }
        float value = roll != null ? roll : player.getRandom().nextFloat();
        // charges stay, clamped to a new highest number (P4), never filled up
        Flasks.changeKeepingCharges(player.registryAccess(), stack,
                s -> Affixes.set(s, slot, Optional.of(new AffixComponents.Entry(affix.key(), value))));
        Component result = affix.value().hasValue()
                ? Component.translatable("commands.flaskborne.affix.set_value", stack.getDisplayName(),
                        AffixTexts.format(value * 100), AffixTexts.format(affix.value().value(value)))
                : Component.translatable("commands.flaskborne.affix.set", stack.getDisplayName());
        c.getSource().sendSuccess(() -> result, true);
        return 1;
    }

    private static int clearAffix(CommandContext<CommandSourceStack> c, AffixSlot slot) throws CommandSyntaxException {
        ServerPlayer player = c.getSource().getPlayerOrException();
        ItemStack stack = player.getMainHandItem();
        if (!Flasks.isFlask(stack)) {
            c.getSource().sendFailure(Component.translatable("commands.flaskborne.affix.no_flask"));
            return 0;
        }
        int removed = 0;
        for (AffixSlot s : AffixSlot.values()) {
            if ((slot == null || slot == s) && Affixes.of(stack).get(s).isPresent()) {
                Flasks.changeKeepingCharges(player.registryAccess(), stack, x -> Affixes.set(x, s, Optional.empty()));
                removed++;
            }
        }
        if (removed == 0) {
            c.getSource().sendFailure(Component.translatable("commands.flaskborne.affix.nothing"));
            return 0;
        }
        int count = removed;
        c.getSource().sendSuccess(() -> Component.translatable("commands.flaskborne.affix.cleared", count,
                stack.getDisplayName()), true);
        return removed;
    }

    private static int randomTemplate(CommandContext<CommandSourceStack> c, AffixSlot slot, int count, Collection<ServerPlayer> players) {
        Component name = AffixTemplates.random(slot, 1).getDisplayName();
        for (ServerPlayer player : players) {
            for (ItemStack stack : AffixTemplates.randomStacks(slot, count)) {
                // add() may place only a part of the stack and leave the rest in it
                if (!player.getInventory().add(stack) || !stack.isEmpty()) {
                    player.drop(stack, false);
                }
            }
            c.getSource().sendSuccess(() -> Component.translatable("commands.flaskborne.template.success_count", count, name,
                    player.getDisplayName()), true);
        }
        return players.size();
    }

    private static int template(CommandContext<CommandSourceStack> c, Float roll, Collection<ServerPlayer> players) {
        Holder.Reference<AffixDefinition> affix = affixArgument(c);
        if (affix == null) {
            return 0;
        }
        for (ServerPlayer player : players) {
            ItemStack stack = AffixTemplates.create(affix.key(), roll);
            Component name = stack.getDisplayName();
            if (!player.getInventory().add(stack)) {
                player.drop(stack, false);
            }
            c.getSource().sendSuccess(() -> Component.translatable("commands.flaskborne.template.success", name,
                    player.getDisplayName()), true);
        }
        return players.size();
    }

    private static int reload(CommandContext<CommandSourceStack> c) {
        ConfigValues before = FlaskborneServerConfig.values();
        JsonConfigFile.Result result = FlaskborneServerConfig.load();
        List<String> changes = FlaskborneServerConfig.changesFrom(before);
        FlaskServerEvents.sendSettingsToAll(c.getSource().getServer());
        String path = FlaskborneServerConfig.SPEC.displayPath();
        if (result.broken() != null) {
            c.getSource().sendFailure(Component.translatable("commands.flaskborne.reload.broken", path,
                    result.backup() == null ? "-" : result.backup()));
        } else if (result.warnings() > 0) {
            c.getSource().sendFailure(Component.translatable("commands.flaskborne.reload.warnings", path, result.warnings(),
                    result.backup() == null ? "-" : result.backup()));
        }
        Component message = changes.isEmpty()
                ? Component.translatable("commands.flaskborne.reload.unchanged", path)
                : Component.translatable("commands.flaskborne.reload.changed", path, String.join(", ", changes));
        c.getSource().sendSuccess(() -> message, true);
        return changes.size();
    }

    private static int fill(CommandContext<CommandSourceStack> c, Collection<ServerPlayer> players) {
        int filled = 0;
        for (ServerPlayer player : players) {
            for (int i = 0; i < Services.SLOTS.count(player); i++) {
                if (Flasks.fill(player.registryAccess(), Services.SLOTS.get(player, i)) >= 0) {
                    filled++;
                }
            }
        }
        int count = filled;
        c.getSource().sendSuccess(() -> Component.translatable("commands.flaskborne.fill.success", count, players.size()), true);
        return count;
    }

    private static int charges(CommandContext<CommandSourceStack> c, Collection<ServerPlayer> players, int slot, int value) {
        int changed = 0;
        for (ServerPlayer player : players) {
            Component name = player.getDisplayName();
            if (slot > Services.SLOTS.count(player)) {
                c.getSource().sendFailure(Component.translatable("commands.flaskborne.no_such_slot", name, slot,
                        Services.SLOTS.count(player)));
                continue;
            }
            ItemStack stack = Services.SLOTS.get(player, slot - 1);
            if (stack.isEmpty()) {
                c.getSource().sendFailure(Component.translatable("commands.flaskborne.slot_empty", slot, name));
                continue;
            }
            int now = Flasks.setCharges(player.registryAccess(), stack, value);
            if (now < 0) {
                c.getSource().sendFailure(Component.translatable("commands.flaskborne.slot_unknown", slot, name, keyText(stack)));
                continue;
            }
            changed++;
            int max = FlaskStats.of(player.registryAccess(), stack).maxCharges();
            c.getSource().sendSuccess(() -> Component.translatable("commands.flaskborne.charges.success", slot, name, now, max), true);
        }
        return changed;
    }

    private static int info(CommandContext<CommandSourceStack> c, ServerPlayer player) throws CommandSyntaxException {
        int slots = Services.SLOTS.count(player);
        CommandSourceStack source = c.getSource();
        source.sendSuccess(() -> Component.translatable("commands.flaskborne.info.header", player.getDisplayName(), slots), false);
        for (int i = 0; i < slots; i++) {
            int slot = i + 1;
            ItemStack stack = Services.SLOTS.get(player, i);
            Component line;
            if (stack.isEmpty()) {
                line = Component.translatable("commands.flaskborne.info.empty", slot);
            } else if (!Flasks.isFlask(stack)) {
                line = Component.translatable("commands.flaskborne.info.other", slot, stack.getDisplayName());
            } else {
                FlaskDefinition def = Flasks.validDefinition(player.registryAccess(), stack);
                if (def == null) {
                    line = Component.translatable("commands.flaskborne.info.unknown", slot, keyText(stack));
                } else {
                    int quality = Flasks.quality(stack);
                    FlaskStats stats = FlaskStats.of(player.registryAccess(), stack);
                    int charges = Flasks.charges(stack, stats);
                    int max = stats.maxCharges();
                    // quality only when there is some, like the tooltip
                    line = quality > 0
                            ? Component.translatable("commands.flaskborne.info.flask_quality", slot, stack.getDisplayName(),
                                    keyText(stack), charges, max, quality)
                            : Component.translatable("commands.flaskborne.info.flask", slot, stack.getDisplayName(),
                                    keyText(stack), charges, max);
                }
            }
            source.sendSuccess(() -> line, false);
        }
        return slots;
    }

    private static String keyText(ItemStack stack) {
        var key = Flasks.key(stack);
        return key == null ? "-" : key.location().toString();
    }
}
