package com.uxplima.chat.adapter.inbound.command;

import java.util.Objects;

import com.uxplima.chat.application.Permissions;
import com.uxplima.chat.application.staff.ChatControl;
import com.uxplima.uxmlib.command.Sender;
import com.uxplima.uxmlib.command.annotation.annotations.Arg;
import com.uxplima.uxmlib.command.annotation.annotations.FromConfig;
import com.uxplima.uxmlib.command.annotation.annotations.Permission;
import com.uxplima.uxmlib.command.annotation.annotations.Subcommand;

@FromConfig(value = BroadcastCommand.KEY, fallbackName = "broadcast", description = "Send a message to everyone")
public final class BroadcastCommand {

    public static final String KEY = "broadcast";

    private final ChatControl control;

    public BroadcastCommand(ChatControl control) {
        this.control = Objects.requireNonNull(control, "control");
    }

    @Subcommand("")
    @Permission(Permissions.BROADCAST)
    public void broadcast(Sender sender, @Arg(value = "text", greedy = true) String text) {
        control.broadcast(sender.bukkit().getName(), text);
    }
}
