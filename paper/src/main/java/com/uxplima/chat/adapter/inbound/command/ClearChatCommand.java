package com.uxplima.chat.adapter.inbound.command;

import java.util.Objects;

import org.bukkit.entity.Player;

import com.uxplima.chat.adapter.outbound.paper.Players;
import com.uxplima.chat.application.Permissions;
import com.uxplima.chat.application.staff.ChatControl;
import com.uxplima.uxmlib.command.Sender;
import com.uxplima.uxmlib.command.annotation.annotations.FromConfig;
import com.uxplima.uxmlib.command.annotation.annotations.Permission;
import com.uxplima.uxmlib.command.annotation.annotations.PlayerOnly;
import com.uxplima.uxmlib.command.annotation.annotations.Subcommand;

@FromConfig(value = ClearChatCommand.KEY, fallbackName = "clearchat", description = "Clear the chat")
public final class ClearChatCommand {

    public static final String KEY = "clearchat";

    private final ChatControl control;
    private final Players players;
    private final Replies replies;

    public ClearChatCommand(ChatControl control, Players players, Replies replies) {
        this.control = Objects.requireNonNull(control, "control");
        this.players = Objects.requireNonNull(players, "players");
        this.replies = Objects.requireNonNull(replies, "replies");
    }

    @Subcommand("")
    @Permission(Permissions.CLEARCHAT)
    public void all(Sender sender) {
        control.clear(sender.bukkit().getName());
    }

    @FromConfig(value = "self", fallbackName = "self", description = "Clear only your own chat")
    @Permission(Permissions.CLEARCHAT_SELF)
    @PlayerOnly
    public void self(Sender sender) {
        Player me = sender.player().orElseThrow();
        replies.send(me, control.clearSelf(players.of(me)));
    }
}
