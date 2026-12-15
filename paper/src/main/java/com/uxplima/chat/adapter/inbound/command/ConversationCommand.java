package com.uxplima.chat.adapter.inbound.command;

import java.util.Objects;
import java.util.Optional;

import org.bukkit.entity.Player;

import com.uxplima.chat.application.Permissions;
import com.uxplima.chat.application.social.Conversations;
import com.uxplima.uxmlib.command.Sender;
import com.uxplima.uxmlib.command.annotation.SuggestUsing;
import com.uxplima.uxmlib.command.annotation.annotations.Arg;
import com.uxplima.uxmlib.command.annotation.annotations.FromConfig;
import com.uxplima.uxmlib.command.annotation.annotations.Permission;
import com.uxplima.uxmlib.command.annotation.annotations.PlayerOnly;
import com.uxplima.uxmlib.command.annotation.annotations.Subcommand;

@FromConfig(
        value = ConversationCommand.KEY,
        fallbackName = "conversation",
        description = "Talk to one player with every line you type")
public final class ConversationCommand {

    public static final String KEY = "conversation";

    private final Conversations conversations;
    private final Replies replies;

    public ConversationCommand(Conversations conversations, Replies replies) {
        this.conversations = Objects.requireNonNull(conversations, "conversations");
        this.replies = Objects.requireNonNull(replies, "replies");
    }

    @Subcommand("")
    @Permission(Permissions.MSG_CONVERSATION)
    @PlayerOnly
    public void toggle(
            Sender sender, @Arg(value = "player", optional = true) @SuggestUsing(NetworkNames.KEY) String partner) {
        Player me = sender.player().orElseThrow();
        replies.send(
                me,
                conversations.toggle(me.getUniqueId(), partner.isBlank() ? Optional.empty() : Optional.of(partner)));
    }
}
