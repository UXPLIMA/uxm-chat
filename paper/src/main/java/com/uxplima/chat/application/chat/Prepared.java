package com.uxplima.chat.application.chat;

import java.util.List;
import java.util.Locale;
import java.util.Objects;

import net.kyori.adventure.text.Component;

import com.uxplima.chat.application.text.Body;
import com.uxplima.chat.domain.channel.Channel;
import com.uxplima.chat.domain.line.ChatLine;

public record Prepared(ChatLine line, Channel channel, Body body, Drawings drawings, Mentions.Found mentions) {

    public Prepared {
        Objects.requireNonNull(line, "line");
        Objects.requireNonNull(channel, "channel");
        Objects.requireNonNull(body, "body");
        Objects.requireNonNull(drawings, "drawings");
        Objects.requireNonNull(mentions, "mentions");
    }

    public Component forReader(Locale locale, boolean bedrockClient) {
        return drawings.in(locale).forClient(bedrockClient);
    }

    public Component java() {
        return drawings.fallback().java();
    }

    public Component bedrock() {
        return drawings.fallback().bedrock();
    }

    public List<java.util.UUID> mentionedPlayers() {
        return List.copyOf(mentions.players());
    }
}
