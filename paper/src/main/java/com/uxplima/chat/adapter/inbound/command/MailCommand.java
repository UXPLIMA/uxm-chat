package com.uxplima.chat.adapter.inbound.command;

import java.util.Objects;

import org.bukkit.entity.Player;

import com.uxplima.chat.adapter.outbound.paper.Players;
import com.uxplima.chat.application.Permissions;
import com.uxplima.chat.application.social.MailBox;
import com.uxplima.uxmlib.command.Sender;
import com.uxplima.uxmlib.command.annotation.annotations.Arg;
import com.uxplima.uxmlib.command.annotation.annotations.FromConfig;
import com.uxplima.uxmlib.command.annotation.annotations.Permission;
import com.uxplima.uxmlib.command.annotation.annotations.PlayerOnly;
import com.uxplima.uxmlib.command.annotation.annotations.Subcommand;
import com.uxplima.uxmlib.scheduler.Scheduler;

@FromConfig(value = MailCommand.KEY, fallbackName = "mail", description = "Letters to and from players")
public final class MailCommand {

    public static final String KEY = "mail";

    private final MailBox mail;
    private final Players players;
    private final Replies replies;
    private final Scheduler scheduler;

    public MailCommand(MailBox mail, Players players, Replies replies, Scheduler scheduler) {
        this.mail = Objects.requireNonNull(mail, "mail");
        this.players = Objects.requireNonNull(players, "players");
        this.replies = Objects.requireNonNull(replies, "replies");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
    }

    @Subcommand("")
    @Permission(Permissions.MAIL)
    @PlayerOnly
    public void root(Sender sender) {
        read(sender, 1);
    }

    @FromConfig(value = "read", fallbackName = "read", description = "Read your letters")
    @Permission(Permissions.MAIL)
    @PlayerOnly
    public void read(Sender sender, @Arg(value = "page", optional = true, def = "1", min = 1) int page) {
        Player me = sender.player().orElseThrow();
        var chatter = players.of(me);
        scheduler.async(() -> mail.read(chatter, page).forEach(line -> replies.send(me, line)));
    }

    @FromConfig(value = "send", fallbackName = "send", description = "Leave a letter for a player")
    @Permission(Permissions.MAIL_SEND)
    @PlayerOnly
    public void send(
            Sender sender,
            @Arg("player") @com.uxplima.uxmlib.command.annotation.SuggestUsing(NetworkNames.KEY) String to,
            @Arg(value = "message", greedy = true) String text) {
        Player me = sender.player().orElseThrow();
        var chatter = players.of(me);
        scheduler.async(() -> replies.send(me, mail.send(chatter, to, text)));
    }

    @FromConfig(value = "clear", fallbackName = "clear", description = "Throw away every letter")
    @Permission(Permissions.MAIL)
    @PlayerOnly
    public void clear(Sender sender) {
        Player me = sender.player().orElseThrow();
        var chatter = players.of(me);
        scheduler.async(() -> replies.send(me, mail.clear(chatter)));
    }
}
