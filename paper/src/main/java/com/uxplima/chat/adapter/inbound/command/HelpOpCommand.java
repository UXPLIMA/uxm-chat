package com.uxplima.chat.adapter.inbound.command;

import java.util.Objects;

import org.bukkit.entity.Player;

import com.uxplima.chat.adapter.outbound.paper.Players;
import com.uxplima.chat.application.Permissions;
import com.uxplima.chat.application.staff.HelpOp;
import com.uxplima.uxmlib.command.Sender;
import com.uxplima.uxmlib.command.annotation.annotations.Arg;
import com.uxplima.uxmlib.command.annotation.annotations.FromConfig;
import com.uxplima.uxmlib.command.annotation.annotations.Permission;
import com.uxplima.uxmlib.command.annotation.annotations.PlayerOnly;
import com.uxplima.uxmlib.command.annotation.annotations.Subcommand;

@FromConfig(value = HelpOpCommand.KEY, fallbackName = "helpop", description = "Ask the staff for help")
public final class HelpOpCommand {

    public static final String KEY = "helpop";

    private final HelpOp helpOp;
    private final Players players;
    private final Replies replies;

    public HelpOpCommand(HelpOp helpOp, Players players, Replies replies) {
        this.helpOp = Objects.requireNonNull(helpOp, "helpOp");
        this.players = Objects.requireNonNull(players, "players");
        this.replies = Objects.requireNonNull(replies, "replies");
    }

    @Subcommand("")
    @Permission(Permissions.HELPOP)
    @PlayerOnly
    public void ask(Sender sender, @Arg(value = "question", greedy = true) String text) {
        Player me = sender.player().orElseThrow();
        replies.send(me, helpOp.ask(players.of(me), text));
    }
}
