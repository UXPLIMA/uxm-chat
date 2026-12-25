package com.uxplima.chat.adapter.inbound.command;

import java.util.Objects;

import org.bukkit.entity.Player;

import com.uxplima.chat.adapter.outbound.paper.Players;
import com.uxplima.chat.application.Permissions;
import com.uxplima.chat.application.social.QuickReplies;
import com.uxplima.uxmlib.command.Sender;
import com.uxplima.uxmlib.command.annotation.annotations.Arg;
import com.uxplima.uxmlib.command.annotation.annotations.FromConfig;
import com.uxplima.uxmlib.command.annotation.annotations.Permission;
import com.uxplima.uxmlib.command.annotation.annotations.PlayerOnly;
import com.uxplima.uxmlib.command.annotation.annotations.Subcommand;
import com.uxplima.uxmlib.scheduler.Scheduler;

@FromConfig(value = QuickReplyCommand.KEY, fallbackName = "quickreply", description = "Send a quick reply")
public final class QuickReplyCommand {

    public static final String KEY = "quickreply";

    private final QuickReplies quick;
    private final Players players;
    private final Replies replies;
    private final Scheduler scheduler;

    public QuickReplyCommand(QuickReplies quick, Players players, Replies replies, Scheduler scheduler) {
        this.quick = Objects.requireNonNull(quick, "quick");
        this.players = Objects.requireNonNull(players, "players");
        this.replies = Objects.requireNonNull(replies, "replies");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
    }

    @Subcommand("")
    @Permission(Permissions.QUICKREPLY)
    @PlayerOnly
    public void use(Sender sender, @Arg(value = "slot", min = 1) int slot) {
        Player me = sender.player().orElseThrow();
        var chatter = players.of(me);
        scheduler.async(() -> quick.use(chatter, slot).ifPresent(reply -> replies.send(me, reply)));
    }

    @FromConfig(value = "add", fallbackName = "add", description = "Save a quick reply")
    @Permission(Permissions.QUICKREPLY)
    @PlayerOnly
    public void add(Sender sender, @Arg(value = "message", greedy = true) String text) {
        Player me = sender.player().orElseThrow();
        replies.send(me, quick.add(players.of(me), text));
    }

    @FromConfig(value = "remove", fallbackName = "remove", description = "Delete a quick reply")
    @Permission(Permissions.QUICKREPLY)
    @PlayerOnly
    public void remove(Sender sender, @Arg(value = "slot", min = 1) int slot) {
        Player me = sender.player().orElseThrow();
        replies.send(me, quick.remove(players.of(me), slot));
    }

    @FromConfig(value = "list", fallbackName = "list", description = "List your quick replies")
    @Permission(Permissions.QUICKREPLY)
    @PlayerOnly
    public void list(Sender sender) {
        Player me = sender.player().orElseThrow();
        quick.list(players.of(me)).forEach(line -> replies.send(me, line));
    }
}
