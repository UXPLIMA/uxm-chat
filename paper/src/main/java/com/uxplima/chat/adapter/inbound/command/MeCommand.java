package com.uxplima.chat.adapter.inbound.command;

import java.util.Objects;
import java.util.function.BiConsumer;

import org.bukkit.entity.Player;

import com.uxplima.chat.adapter.outbound.paper.Players;
import com.uxplima.chat.application.Permissions;
import com.uxplima.chat.application.port.Chatter;
import com.uxplima.uxmlib.command.Sender;
import com.uxplima.uxmlib.command.annotation.annotations.Arg;
import com.uxplima.uxmlib.command.annotation.annotations.FromConfig;
import com.uxplima.uxmlib.command.annotation.annotations.Permission;
import com.uxplima.uxmlib.command.annotation.annotations.PlayerOnly;
import com.uxplima.uxmlib.command.annotation.annotations.Subcommand;

@FromConfig(value = MeCommand.KEY, fallbackName = "me", description = "Describe what you are doing")
public final class MeCommand {

    public static final String KEY = "me";

    private final Players players;
    private final BiConsumer<Chatter, String> act;

    public MeCommand(Players players, BiConsumer<Chatter, String> act) {
        this.players = Objects.requireNonNull(players, "players");
        this.act = Objects.requireNonNull(act, "act");
    }

    @Subcommand("")
    @Permission(Permissions.ME)
    @PlayerOnly
    public void me(Sender sender, @Arg(value = "action", greedy = true) String action) {
        Player me = sender.player().orElseThrow();
        act.accept(players.of(me), action);
    }
}
