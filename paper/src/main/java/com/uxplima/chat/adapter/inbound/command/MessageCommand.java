package com.uxplima.chat.adapter.inbound.command;

import java.util.Objects;

import com.uxplima.chat.adapter.outbound.paper.Players;
import com.uxplima.chat.application.Permissions;
import com.uxplima.chat.application.social.PrivateMessages;
import com.uxplima.uxmlib.command.Sender;
import com.uxplima.uxmlib.command.annotation.SuggestUsing;
import com.uxplima.uxmlib.command.annotation.annotations.Arg;
import com.uxplima.uxmlib.command.annotation.annotations.FromConfig;
import com.uxplima.uxmlib.command.annotation.annotations.Permission;
import com.uxplima.uxmlib.command.annotation.annotations.PlayerOnly;
import com.uxplima.uxmlib.command.annotation.annotations.Subcommand;
import com.uxplima.uxmlib.scheduler.Scheduler;

@FromConfig(value = MessageCommand.KEY, fallbackName = "msg", description = "Send a private message")
public final class MessageCommand {

    public static final String KEY = "msg";

    private final PrivateMessages messages;
    private final Players players;
    private final Scheduler scheduler;

    public MessageCommand(PrivateMessages messages, Players players, Scheduler scheduler) {
        this.messages = Objects.requireNonNull(messages, "messages");
        this.players = Objects.requireNonNull(players, "players");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
    }

    @Subcommand("")
    @Permission(Permissions.MSG)
    @PlayerOnly
    public void send(
            Sender sender,
            @Arg("player") @SuggestUsing(NetworkNames.KEY) String to,
            @Arg(value = "message", greedy = true) String text) {
        var me = players.of(sender.player().orElseThrow());
        scheduler.async(() -> messages.send(me, to, text));
    }
}
