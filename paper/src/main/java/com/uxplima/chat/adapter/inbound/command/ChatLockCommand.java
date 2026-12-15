package com.uxplima.chat.adapter.inbound.command;

import java.util.Objects;

import com.uxplima.chat.application.Permissions;
import com.uxplima.chat.application.staff.ChatControl;
import com.uxplima.uxmlib.command.Sender;
import com.uxplima.uxmlib.command.annotation.annotations.FromConfig;
import com.uxplima.uxmlib.command.annotation.annotations.Permission;
import com.uxplima.uxmlib.command.annotation.annotations.Subcommand;

@FromConfig(value = ChatLockCommand.KEY, fallbackName = "chatlock", description = "Close or open the chat")
public final class ChatLockCommand {

    public static final String KEY = "chatlock";

    private final ChatControl control;

    public ChatLockCommand(ChatControl control) {
        this.control = Objects.requireNonNull(control, "control");
    }

    @Subcommand("")
    @Permission(Permissions.CHATLOCK)
    public void toggle(Sender sender) {
        control.lock(sender.bukkit().getName(), !control.locked());
    }
}
