package com.uxplima.chat.adapter.inbound.command;

import java.time.Duration;
import java.util.Objects;
import java.util.Optional;

import org.bukkit.entity.Player;

import com.uxplima.chat.adapter.outbound.paper.Players;
import com.uxplima.chat.application.Permissions;
import com.uxplima.chat.application.channel.ChannelService;
import com.uxplima.chat.application.chat.Readers;
import com.uxplima.chat.application.message.ChatKeys;
import com.uxplima.chat.application.port.Chatter;
import com.uxplima.chat.domain.channel.Channel;
import com.uxplima.uxmlib.command.Sender;
import com.uxplima.uxmlib.command.annotation.PlayerNames;
import com.uxplima.uxmlib.command.annotation.SuggestUsing;
import com.uxplima.uxmlib.command.annotation.annotations.Arg;
import com.uxplima.uxmlib.command.annotation.annotations.FromConfig;
import com.uxplima.uxmlib.command.annotation.annotations.Permission;
import com.uxplima.uxmlib.command.annotation.annotations.PlayerOnly;
import com.uxplima.uxmlib.command.annotation.annotations.Subcommand;
import com.uxplima.uxmlib.text.Text;

@FromConfig(
        value = ChannelCommand.KEY,
        fallbackName = "channel",
        description = "Choose the channels you speak in and hear")
public final class ChannelCommand {

    public static final String KEY = "channel";
    public static final String CHANNELS = "uxmchat:channels";

    private final ChannelService channels;
    private final Players players;
    private final Replies replies;
    private final Readers readers;
    private final java.util.function.Supplier<com.uxplima.chat.domain.channel.ChannelCatalog> catalog;

    public ChannelCommand(
            ChannelService channels,
            Players players,
            Replies replies,
            Readers readers,
            java.util.function.Supplier<com.uxplima.chat.domain.channel.ChannelCatalog> catalog) {
        this.channels = Objects.requireNonNull(channels, "channels");
        this.players = Objects.requireNonNull(players, "players");
        this.replies = Objects.requireNonNull(replies, "replies");
        this.readers = Objects.requireNonNull(readers, "readers");
        this.catalog = Objects.requireNonNull(catalog, "catalog");
    }

    @Subcommand("")
    @Permission(Permissions.CHANNEL_USE)
    @PlayerOnly
    public void root(Sender sender) {
        list(sender);
    }

    @FromConfig(value = "switch", fallbackName = "switch", description = "Speak in a channel")
    @Permission(Permissions.CHANNEL_USE)
    @PlayerOnly
    public void switchTo(Sender sender, @Arg("channel") @SuggestUsing(CHANNELS) String channel) {
        replies.send(sender.bukkit(), channels.switchTo(me(sender), channel));
    }

    @FromConfig(value = "join", fallbackName = "join", description = "Start hearing a channel")
    @Permission(Permissions.CHANNEL_USE)
    @PlayerOnly
    public void join(Sender sender, @Arg("channel") @SuggestUsing(CHANNELS) String channel) {
        replies.send(sender.bukkit(), channels.join(me(sender), channel));
    }

    @FromConfig(value = "leave", fallbackName = "leave", description = "Stop hearing a channel")
    @Permission(Permissions.CHANNEL_USE)
    @PlayerOnly
    public void leave(Sender sender, @Arg("channel") @SuggestUsing(CHANNELS) String channel) {
        replies.send(sender.bukkit(), channels.leave(me(sender), channel));
    }

    @FromConfig(value = "list", fallbackName = "list", description = "List the channels you can hear")
    @Permission(Permissions.CHANNEL_USE)
    @PlayerOnly
    public void list(Sender sender) {
        Chatter me = me(sender);
        replies.messages().send(sender.bukkit(), ChatKeys.CHANNEL_LIST_HEADER);
        for (Channel channel : channels.readable(me)) {
            replies.messages()
                    .send(
                            sender.bukkit(),
                            ChatKeys.CHANNEL_LIST_ENTRY,
                            Text.parsed(
                                    "channel", replies.messages().expandLine(sender.bukkit(), channel.displayName())),
                            Text.component(
                                    "state",
                                    replies.messages().render(sender.bukkit(), channels.stateOf(me, channel))));
        }
    }

    @FromConfig(value = "info", fallbackName = "info", description = "Show a channel's details")
    @Permission(Permissions.CHANNEL_USE)
    public void info(Sender sender, @Arg("channel") @SuggestUsing(CHANNELS) String name) {
        Optional<Channel> found = channels.find(name);
        if (found.isEmpty()
                || sender.player()
                        .map(player -> !ChannelService.mayRead(players.of(player), found.get()))
                        .orElse(false)) {
            replies.messages().send(sender.bukkit(), ChatKeys.CHANNEL_UNKNOWN, Text.placeholder("input", name));
            return;
        }
        Channel channel = found.get();
        long listeners = players.all().stream()
                .filter(chatter -> readers.hears(chatter, channel, catalog.get()))
                .count();
        replies.messages()
                .send(
                        sender.bukkit(),
                        ChatKeys.CHANNEL_INFO,
                        Text.parsed("channel", replies.messages().expandLine(sender.bukkit(), channel.displayName())),
                        Text.placeholder("kind", channel.kind().name().toLowerCase(java.util.Locale.ROOT)),
                        Text.placeholder("scope", channel.scope().name().toLowerCase(java.util.Locale.ROOT)),
                        Text.placeholder("slowmode", channel.slowmode().toSeconds() + "s"),
                        Text.placeholder("listeners", String.valueOf(listeners)));
    }

    @FromConfig(value = "lock", fallbackName = "lock", description = "Let only staff speak in a channel")
    @Permission(Permissions.CHANNEL_LOCK)
    public void lock(Sender sender, @Arg("channel") @SuggestUsing(CHANNELS) String channel) {
        replies.send(sender.bukkit(), channels.lock(channel, true));
    }

    @FromConfig(value = "unlock", fallbackName = "unlock", description = "Let everyone speak in a channel again")
    @Permission(Permissions.CHANNEL_LOCK)
    public void unlock(Sender sender, @Arg("channel") @SuggestUsing(CHANNELS) String channel) {
        replies.send(sender.bukkit(), channels.lock(channel, false));
    }

    @FromConfig(
            value = "slowmode",
            fallbackName = "slowmode",
            description = "Set how long a player waits between two lines")
    @Permission(Permissions.CHANNEL_SLOWMODE)
    public void slowmode(
            Sender sender,
            @Arg("channel") @SuggestUsing(CHANNELS) String channel,
            @Arg(value = "seconds", min = 0, max = 3600) int seconds) {
        replies.send(sender.bukkit(), channels.slowmode(channel, Duration.ofSeconds(seconds)));
    }

    @FromConfig(value = "force", fallbackName = "force", description = "Move a player into a channel")
    @Permission(Permissions.CHANNEL_FORCE)
    public void force(
            Sender sender,
            @Arg("player") @SuggestUsing(PlayerNames.KEY) String player,
            @Arg("channel") @SuggestUsing(CHANNELS) String channel) {
        Optional<Chatter> target = players.byName(player);
        if (target.isEmpty()) {
            replies.messages().send(sender.bukkit(), ChatKeys.PLAYER_UNKNOWN, Text.placeholder("input", player));
            return;
        }
        replies.send(sender.bukkit(), channels.force(target.get(), channel));
    }

    @FromConfig(value = "kick", fallbackName = "kick", description = "Remove a player from a channel")
    @Permission(Permissions.CHANNEL_KICK)
    public void kick(
            Sender sender,
            @Arg("player") @SuggestUsing(PlayerNames.KEY) String player,
            @Arg("channel") @SuggestUsing(CHANNELS) String channel) {
        Optional<Chatter> target = players.byName(player);
        if (target.isEmpty()) {
            replies.messages().send(sender.bukkit(), ChatKeys.PLAYER_UNKNOWN, Text.placeholder("input", player));
            return;
        }
        replies.send(sender.bukkit(), channels.kick(target.get(), channel));
        channels.find(channel)
                .ifPresent(found -> replies.messages()
                        .send(
                                target.get().audience(),
                                ChatKeys.CHANNEL_KICKED_YOU,
                                Text.parsed(
                                        "channel",
                                        replies.messages()
                                                .expandLine(target.get().audience(), found.displayName()))));
    }

    private Chatter me(Sender sender) {
        Player player = sender.player().orElseThrow(() -> new IllegalStateException("guarded by @PlayerOnly"));
        return players.of(player);
    }
}
