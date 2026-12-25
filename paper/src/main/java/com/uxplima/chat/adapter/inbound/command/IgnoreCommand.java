package com.uxplima.chat.adapter.inbound.command;

import java.util.Locale;
import java.util.Objects;

import org.bukkit.entity.Player;

import com.uxplima.chat.adapter.outbound.paper.Players;
import com.uxplima.chat.application.Permissions;
import com.uxplima.chat.application.social.Ignores;
import com.uxplima.chat.domain.social.IgnoreMode;
import com.uxplima.uxmlib.command.Sender;
import com.uxplima.uxmlib.command.annotation.SuggestUsing;
import com.uxplima.uxmlib.command.annotation.annotations.Arg;
import com.uxplima.uxmlib.command.annotation.annotations.FromConfig;
import com.uxplima.uxmlib.command.annotation.annotations.Permission;
import com.uxplima.uxmlib.command.annotation.annotations.PlayerOnly;
import com.uxplima.uxmlib.command.annotation.annotations.Subcommand;
import com.uxplima.uxmlib.scheduler.Scheduler;

@FromConfig(value = IgnoreCommand.KEY, fallbackName = "ignore", description = "Ignore a player")
public final class IgnoreCommand {

    public static final String KEY = "ignore";
    public static final String MODES = "uxmchat:ignore-modes";

    private final Ignores ignores;
    private final Players players;
    private final Replies replies;
    private final Scheduler scheduler;

    public IgnoreCommand(Ignores ignores, Players players, Replies replies, Scheduler scheduler) {
        this.ignores = Objects.requireNonNull(ignores, "ignores");
        this.players = Objects.requireNonNull(players, "players");
        this.replies = Objects.requireNonNull(replies, "replies");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
    }

    @Subcommand("")
    @Permission(Permissions.IGNORE)
    @PlayerOnly
    public void ignore(
            Sender sender,
            @Arg("player") @SuggestUsing(NetworkNames.KEY) String target,
            @Arg(value = "what", optional = true, def = "all") @SuggestUsing(MODES) String what) {
        Player me = sender.player().orElseThrow();
        IgnoreMode mode;
        try {
            mode = IgnoreMode.valueOf(what.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException unknown) {
            mode = IgnoreMode.ALL;
        }
        IgnoreMode chosen = mode;
        var chatter = players.of(me);
        scheduler.async(() -> replies.send(me, ignores.ignore(chatter, target, chosen)));
    }

    @FromConfig(value = "remove", fallbackName = "remove", description = "Stop ignoring a player")
    @Permission(Permissions.IGNORE)
    @PlayerOnly
    public void remove(Sender sender, @Arg("player") String target) {
        Player me = sender.player().orElseThrow();
        var chatter = players.of(me);
        scheduler.async(() -> replies.send(me, ignores.unignore(chatter, target)));
    }

    @FromConfig(value = "list", fallbackName = "list", description = "List the players you ignore")
    @Permission(Permissions.IGNORE)
    @PlayerOnly
    public void list(Sender sender) {
        Player me = sender.player().orElseThrow();
        var chatter = players.of(me);
        scheduler.async(() -> ignores.list(chatter).forEach(line -> replies.send(me, line)));
    }
}
