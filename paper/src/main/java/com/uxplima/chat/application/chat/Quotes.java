package com.uxplima.chat.application.chat;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;

import com.uxplima.chat.application.Reply;
import com.uxplima.chat.application.message.ChatKeys;
import com.uxplima.chat.application.port.Chatter;
import com.uxplima.chat.domain.line.LineId;
import com.uxplima.uxmlib.text.Text;
import com.uxplima.uxmlib.text.message.Messages;

public final class Quotes {

    private static final int SHOWN = 60;

    private final ChatService chat;
    private final LineDelivery delivery;
    private final ReaderBuffer buffer;
    private final Messages messages;
    private final Supplier<ChatRules> rules;

    public Quotes(
            ChatService chat,
            LineDelivery delivery,
            ReaderBuffer buffer,
            Messages messages,
            Supplier<ChatRules> rules) {
        this.chat = Objects.requireNonNull(chat, "chat");
        this.delivery = Objects.requireNonNull(delivery, "delivery");
        this.buffer = Objects.requireNonNull(buffer, "buffer");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.rules = Objects.requireNonNull(rules, "rules");
    }

    public Optional<Reply> quote(Chatter speaker, UUID lineId, String text) {
        Optional<ReaderBuffer.Entry> quoted = buffer.find(speaker.id(), new LineId(lineId));
        if (quoted.isEmpty()) {
            return Optional.of(Reply.of(ChatKeys.QUOTE_GONE));
        }
        String words = quoted.get().plain();
        if (words.length() > SHOWN) {
            words = words.substring(0, SHOWN) + "...";
        }
        Component header = messages.render(
                Audience.empty(),
                ChatKeys.QUOTE_HEADER,
                Text.placeholder("player", quoted.get().senderName()),
                Text.placeholder("text", words));
        ChatService.Result result =
                chat.speakIn(speaker, chat.activeChannel(speaker, rules.get().channels()), text, false);
        switch (result) {
            case ChatService.Refused refused -> {
                return Optional.of(refused.refusal());
            }
            case ChatService.Dropped dropped -> {
                return Optional.empty();
            }
            case ChatService.Shadowed shadowed -> delivery.sendShadowed(speaker, under(header, shadowed.line()));
            case ChatService.Sent sent -> {
                Prepared line = under(header, sent.line());
                delivery.send(line, sent.readers());
                delivery.after(speaker, line, sent.readers());
            }
        }
        return Optional.empty();
    }

    private static Prepared under(Component header, Prepared line) {
        return new Prepared(
                line.line(),
                line.channel(),
                line.body(),
                line.drawings()
                        .map(drawn -> new Drawings.Drawn(
                                header.appendNewline().append(drawn.java()),
                                header.appendNewline().append(drawn.bedrock()))),
                line.mentions());
    }
}
