package com.uxplima.chat.adapter.inbound.command;

import java.util.Objects;
import java.util.UUID;

import com.uxplima.chat.application.message.StaffKeys;
import com.uxplima.chat.application.staff.ChatControl;
import com.uxplima.chat.domain.line.LineId;
import com.uxplima.uxmlib.command.Sender;
import com.uxplima.uxmlib.command.annotation.annotations.Arg;
import com.uxplima.uxmlib.command.annotation.annotations.FromConfig;
import com.uxplima.uxmlib.command.annotation.annotations.Permission;
import com.uxplima.uxmlib.command.annotation.annotations.Subcommand;

@FromConfig(value = ChatDeleteCommand.KEY, fallbackName = "chatdelete", description = "Delete a chat message")
public final class ChatDeleteCommand {

    public static final String KEY = "chatdelete";

    private final ChatControl control;
    private final Replies replies;

    public ChatDeleteCommand(ChatControl control, Replies replies) {
        this.control = Objects.requireNonNull(control, "control");
        this.replies = Objects.requireNonNull(replies, "replies");
    }

    @Subcommand("")
    @Permission(ChatControl.DELETE)
    public void delete(Sender sender, @Arg("line") String line) {
        LineId id;
        try {
            id = new LineId(UUID.fromString(line));
        } catch (IllegalArgumentException unreadable) {
            replies.messages().send(sender.bukkit(), StaffKeys.LINE_NOT_FOUND);
            return;
        }
        replies.send(sender.bukkit(), control.delete(sender.bukkit().getName(), id));
    }
}
