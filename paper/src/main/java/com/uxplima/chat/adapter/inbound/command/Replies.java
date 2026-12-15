package com.uxplima.chat.adapter.inbound.command;

import java.util.Objects;

import org.bukkit.command.CommandSender;

import com.uxplima.chat.application.Reply;
import com.uxplima.uxmlib.text.message.Messages;

public final class Replies {

    private final Messages messages;

    public Replies(Messages messages) {
        this.messages = Objects.requireNonNull(messages, "messages");
    }

    public void send(CommandSender to, Reply reply) {
        if (reply.isSilent()) {
            return;
        }
        messages.send(to, reply.key(), reply.valuesFor(messages, to));
    }

    public Messages messages() {
        return messages;
    }
}
