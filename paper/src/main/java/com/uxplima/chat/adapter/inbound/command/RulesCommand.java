package com.uxplima.chat.adapter.inbound.command;

import java.util.Objects;

import org.bukkit.entity.Player;

import com.uxplima.chat.adapter.outbound.paper.Players;
import com.uxplima.chat.application.Permissions;
import com.uxplima.chat.application.staff.RulesGate;
import com.uxplima.uxmlib.command.Sender;
import com.uxplima.uxmlib.command.annotation.annotations.FromConfig;
import com.uxplima.uxmlib.command.annotation.annotations.Permission;
import com.uxplima.uxmlib.command.annotation.annotations.PlayerOnly;
import com.uxplima.uxmlib.command.annotation.annotations.Subcommand;

@FromConfig(value = RulesCommand.KEY, fallbackName = "rules", description = "Read the server rules")
public final class RulesCommand {

    public static final String KEY = "rules";

    private final RulesGate rules;
    private final Players players;
    private final Replies replies;

    public RulesCommand(RulesGate rules, Players players, Replies replies) {
        this.rules = Objects.requireNonNull(rules, "rules");
        this.players = Objects.requireNonNull(players, "players");
        this.replies = Objects.requireNonNull(replies, "replies");
    }

    @Subcommand("")
    @Permission(Permissions.RULES)
    @PlayerOnly
    public void show(Sender sender) {
        Player me = sender.player().orElseThrow();
        rules.show(players.of(me)).forEach(line -> replies.send(me, line));
    }

    @FromConfig(value = "accept", fallbackName = "accept", description = "Accept the rules")
    @Permission(Permissions.RULES)
    @PlayerOnly
    public void accept(Sender sender) {
        Player me = sender.player().orElseThrow();
        replies.send(me, rules.accept(players.of(me)));
    }
}
