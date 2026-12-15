package com.uxplima.chat.application.social;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;

import net.kyori.adventure.text.Component;

import com.uxplima.chat.application.chat.ChatService;
import com.uxplima.chat.application.chat.Decorations;
import com.uxplima.chat.application.chat.Emojis;
import com.uxplima.chat.application.chat.LineRenderer;
import com.uxplima.chat.application.chat.Tokens;
import com.uxplima.chat.application.port.Chatter;
import com.uxplima.chat.application.text.Body;
import com.uxplima.chat.application.text.Insert;
import com.uxplima.uxmlib.text.Text;

public final class PrivateText {

    private final Supplier<Emojis> emojis;
    private final Tokens tokens;
    private final Supplier<Decorations> decorations;

    public PrivateText(Supplier<Emojis> emojis, Tokens tokens, Supplier<Decorations> decorations) {
        this.emojis = Objects.requireNonNull(emojis, "emojis");
        this.tokens = Objects.requireNonNull(tokens, "tokens");
        this.decorations = Objects.requireNonNull(decorations, "decorations");
    }

    public String styled(Chatter writer, String text) {
        List<Insert> inserts = new ArrayList<>(emojis.get().find(text, writer));
        inserts.addAll(tokens.find(text, writer));
        Body body = decorations.get().colour(writer, Body.of(text, inserts, ChatService.allowedCodes(writer)));
        Component drawn = LineRenderer.draw(body.source(), body.resolvers(), LineRenderer.JAVA);
        return Text.serialize(drawn);
    }

    public static Component draw(String styled, boolean bedrock) {
        return LineRenderer.draw(styled, List.of(), bedrock ? LineRenderer.BEDROCK : LineRenderer.JAVA);
    }
}
