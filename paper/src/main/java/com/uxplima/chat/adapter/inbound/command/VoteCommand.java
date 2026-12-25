package com.uxplima.chat.adapter.inbound.command;

import java.util.Objects;

import org.bukkit.entity.Player;

import com.uxplima.chat.adapter.outbound.paper.Players;
import com.uxplima.chat.application.Permissions;
import com.uxplima.chat.application.staff.Polls;
import com.uxplima.uxmlib.command.Sender;
import com.uxplima.uxmlib.command.annotation.annotations.Arg;
import com.uxplima.uxmlib.command.annotation.annotations.FromConfig;
import com.uxplima.uxmlib.command.annotation.annotations.Permission;
import com.uxplima.uxmlib.command.annotation.annotations.PlayerOnly;
import com.uxplima.uxmlib.command.annotation.annotations.Subcommand;

@FromConfig(value = VoteCommand.KEY, fallbackName = "vote", description = "Vote in the running poll")
public final class VoteCommand {

    public static final String KEY = "vote";

    private final Polls polls;
    private final Players players;
    private final Replies replies;

    public VoteCommand(Polls polls, Players players, Replies replies) {
        this.polls = Objects.requireNonNull(polls, "polls");
        this.players = Objects.requireNonNull(players, "players");
        this.replies = Objects.requireNonNull(replies, "replies");
    }

    @Subcommand("")
    @Permission(Permissions.VOTE)
    @PlayerOnly
    public void vote(Sender sender, @Arg(value = "answer", min = 1, max = 20) int number) {
        Player me = sender.player().orElseThrow();
        replies.send(me, polls.vote(players.of(me), number));
    }
}
