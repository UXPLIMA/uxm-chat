package com.uxplima.chat.application.cosmetic;

import java.time.Clock;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;

import com.uxplima.chat.application.chat.Decorations;
import com.uxplima.chat.application.port.Chatter;
import com.uxplima.chat.application.text.Body;
import com.uxplima.chat.application.text.Words;

public final class CosmeticDecorations implements Decorations {

    private final Optional<Tags> tags;
    private final Optional<Colours> colours;
    private final Clock clock;
    private final Words words;

    public CosmeticDecorations(Optional<Tags> tags, Optional<Colours> colours, Clock clock, Words words) {
        this.tags = Objects.requireNonNull(tags, "tags");
        this.colours = Objects.requireNonNull(colours, "colours");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.words = Objects.requireNonNull(words, "words");
    }

    @Override
    public Function<Locale, String> tag(Chatter speaker) {
        if (tags.isEmpty()) {
            return locale -> "";
        }
        Optional<String> shown = tags.get().shown(speaker, clock.millis());
        String wrapper = tags.get().catalog().wrapper();
        return locale -> shown.map(source -> wrapper.replace("<tag>", words.in(locale, source)))
                .orElse("");
    }

    @Override
    public Body colour(Chatter speaker, Body body) {
        return colours.map(found -> found.paint(speaker, body)).orElse(body);
    }
}
