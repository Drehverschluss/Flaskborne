package com.drehverschluss.flaskborne.command;

import com.drehverschluss.flaskborne.config.ConfigValues;
import com.drehverschluss.flaskborne.config.FlaskborneServerConfig;
import com.drehverschluss.flaskborne.config.JsonConfigFile;
import com.drehverschluss.flaskborne.event.FlaskServerEvents;
import com.drehverschluss.flaskborne.flask.FlaskDefinition;
import com.drehverschluss.flaskborne.flask.Flasks;
import com.drehverschluss.flaskborne.platform.Services;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.Collection;
import java.util.List;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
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
 * </ul>
 * Charges are changed on the stack in the slot, so the slot mod syncs them to the client.
 */
public final class FlaskborneCommand {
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
                                .executes(c -> info(c, EntityArgument.getPlayer(c, "target"))))));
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
            FlaskDefinition def = Flasks.validDefinition(player.registryAccess(), stack);
            int max = Flasks.maxCharges(def, Flasks.quality(stack));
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
                    int charges = Flasks.charges(stack, def);
                    int max = Flasks.maxCharges(def, quality);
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
