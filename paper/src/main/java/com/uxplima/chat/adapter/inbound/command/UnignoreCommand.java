package com.uxplima.chat.adapter.inbound.command;

import java.util.Objects;

import org.bukkit.entity.Player;

import com.uxplima.chat.adapter.outbound.paper.Players;
import com.uxplima.chat.application.Permissions;
import com.uxplima.chat.application.social.Ignores;
import com.uxplima.uxmlib.command.Sender;
import com.uxplima.uxmlib.command.annotation.annotations.Arg;
import com.uxplima.uxmlib.command.annotation.annotations.FromConfig;
import com.uxplima.uxmlib.command.annotation.annotations.Permission;
import com.uxplima.uxmlib.command.annotation.annotations.PlayerOnly;
import com.uxplima.uxmlib.command.annotation.annotations.Subcommand;
import com.uxplima.uxmlib.scheduler.Scheduler;

@FromConfig(value = UnignoreCommand.KEY, fallbackName = "unignore", description = "Stop ignoring a player")
public final class UnignoreCommand {

    public static final String KEY = "unignore";

    private final Ignores ignores;
    private final Players players;
    private final Replies replies;
    private final Scheduler scheduler;

    public UnignoreCommand(Ignores ignores, Players players, Replies replies, Scheduler scheduler) {
        this.ignores = Objects.requireNonNull(ignores, "ignores");
        this.players = Objects.requireNonNull(players, "players");
        this.replies = Objects.requireNonNull(replies, "replies");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
    }

    @Subcommand("")
    @Permission(Permissions.IGNORE)
    @PlayerOnly
    public void unignore(Sender sender, @Arg("player") String target) {
        Player me = sender.player().orElseThrow();
        var chatter = players.of(me);
        scheduler.async(() -> replies.send(me, ignores.unignore(chatter, target)));
    }
}
