package com.uxplima.chat.application.chat;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

import com.uxplima.chat.application.port.Chatter;
import com.uxplima.uxmlib.text.message.MessageKey;
import com.uxplima.uxmlib.text.message.Messages;

public final class KeptLines {

    private KeptLines() {}

    public static void send(Messages messages, Chatter reader, MessageKey key, TagResolver... resolvers) {
        Component line = messages.render(reader.audience(), key, resolvers);
        reader.audience().sendMessage(line);
        reader.keep(line);
    }
}
