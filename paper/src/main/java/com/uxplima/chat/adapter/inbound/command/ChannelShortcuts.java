package com.uxplima.chat.adapter.inbound.command;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import io.papermc.paper.command.brigadier.CommandSourceStack;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.uxplima.chat.adapter.outbound.paper.Players;
import com.uxplima.chat.application.Permissions;
import com.uxplima.chat.application.channel.ChannelService;
import com.uxplima.chat.application.chat.ChatService;
import com.uxplima.chat.application.chat.LineDelivery;
import com.uxplima.chat.application.message.Keys;
import com.uxplima.chat.application.port.Chatter;
import com.uxplima.chat.domain.channel.Channel;
import com.uxplima.chat.domain.channel.ChannelCatalog;
import com.uxplima.uxmlib.command.Cmd;
import com.uxplima.uxmlib.command.CommandRegistrar;
import com.uxplima.uxmlib.command.Gate;
import com.uxplima.uxmlib.command.Sender;

public final class ChannelShortcuts {

    private final Players players;
    private final ChannelService channels;
    private final ChatService chat;
    private final LineDelivery delivery;
    private final Replies replies;

    public ChannelShortcuts(
            Players players, ChannelService channels, ChatService chat, LineDelivery delivery, Replies replies) {
        this.players = Objects.requireNonNull(players, "players");
        this.channels = Objects.requireNonNull(channels, "channels");
        this.chat = Objects.requireNonNull(chat, "chat");
        this.delivery = Objects.requireNonNull(delivery, "delivery");
        this.replies = Objects.requireNonNull(replies, "replies");
    }

    public void register(JavaPlugin plugin, ChannelCatalog catalog) {
        for (Channel channel : catalog.all()) {
            if (channel.shortcut().isBlank()) {
                continue;
            }
            String id = channel.id().value();
            CommandRegistrar.register(
                    plugin,
                    Cmd.literal(channel.shortcut())
                            .requires(Gate.permission(Permissions.CHANNEL_USE))
                            .executes(context -> switchTo(context, id))
                            .then(Cmd.argument("message", StringArgumentType.greedyString())
                                    .executes(context -> say(context, id)))
                            .build(),
                    "Speak in " + id,
                    List.of(),
                    (source, gate) -> replies.messages().send(Sender.audience(source), Keys.COMMAND_NO_PERMISSION));
        }
    }

    private int switchTo(CommandContext<CommandSourceStack> context, String id) {
        Optional<Player> player = Sender.of(context.getSource()).player();
        player.ifPresent(found -> replies.send(found, channels.switchTo(players.of(found), id)));
        return Cmd.OK;
    }

    private int say(CommandContext<CommandSourceStack> context, String id) {
        Optional<Player> player = Sender.of(context.getSource()).player();
        Optional<Channel> channel = channels.find(id);
        if (player.isEmpty() || channel.isEmpty()) {
            return Cmd.OK;
        }
        Chatter speaker = players.of(player.get());
        String text = StringArgumentType.getString(context, "message");
        switch (chat.speakIn(speaker, channel.get(), text, false)) {
            case ChatService.Refused refused -> replies.send(player.get(), refused.refusal());
            case ChatService.Dropped dropped -> {}
            case ChatService.Shadowed shadowed -> delivery.sendShadowed(speaker, shadowed.line());
            case ChatService.Sent sent -> {
                delivery.send(sent.line(), sent.readers());
                delivery.after(speaker, sent.line(), sent.readers());
            }
        }
        return Cmd.OK;
    }
}
