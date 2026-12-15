package com.uxplima.chat.adapter.inbound.command;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;

import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import io.papermc.paper.command.brigadier.CommandSourceStack;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.uxplima.chat.adapter.outbound.paper.Players;
import com.uxplima.chat.application.custom.CustomCommands;
import com.uxplima.chat.application.message.Keys;
import com.uxplima.chat.domain.command.CustomCommand;
import com.uxplima.uxmlib.command.Cmd;
import com.uxplima.uxmlib.command.CommandRegistrar;
import com.uxplima.uxmlib.command.Gate;
import com.uxplima.uxmlib.command.Sender;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.text.message.Messages;

public final class CustomCommandRegistrar {

    private final CustomCommands commands;
    private final Players players;
    private final Messages messages;
    private final Scheduler scheduler;

    public CustomCommandRegistrar(CustomCommands commands, Players players, Messages messages, Scheduler scheduler) {
        this.commands = Objects.requireNonNull(commands, "commands");
        this.players = Objects.requireNonNull(players, "players");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
    }

    public void register(JavaPlugin plugin, List<CustomCommand> defined) {
        for (CustomCommand command : defined) {
            LiteralArgumentBuilder<CommandSourceStack> node = Cmd.literal(command.name())
                    .requires(command.permission().isBlank() ? Gate.open() : Gate.permission(command.permission()))
                    .executes(context -> run(context, command, ""))
                    .then(Cmd.argument("words", StringArgumentType.greedyString())
                            .executes(
                                    context -> run(context, command, StringArgumentType.getString(context, "words"))));
            CommandRegistrar.register(
                    plugin,
                    node.build(),
                    command.description(),
                    command.aliases(),
                    (source, gate) -> messages.send(Sender.audience(source), Keys.COMMAND_NO_PERMISSION));
        }
    }

    private int run(CommandContext<CommandSourceStack> context, CustomCommand command, String written) {
        Sender sender = Sender.of(context.getSource());
        if (!(sender.bukkit() instanceof Player player)) {
            return Cmd.OK;
        }
        List<String> words =
                written.isBlank() ? List.of() : Arrays.asList(written.strip().split("\\s+", -1));
        var chatter = players.of(player);
        scheduler.async(() -> {
            switch (commands.run(chatter, command, words)) {
                case CustomCommands.Usage usage -> {
                    if (!usage.line().isBlank()) {
                        player.sendMessage(messages.renderLine(player, usage.line()));
                    }
                }
                case CustomCommands.Wait wait ->
                    messages.send(player, wait.reply().key(), wait.reply().valuesFor(messages, player));
                case CustomCommands.Ran ran -> {}
            }
        });
        return Cmd.OK;
    }
}
