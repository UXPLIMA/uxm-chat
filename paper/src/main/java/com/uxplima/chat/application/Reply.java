package com.uxplima.chat.application;

import java.util.List;
import java.util.Locale;
import java.util.Objects;

import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

import com.uxplima.chat.application.text.Worded;
import com.uxplima.uxmlib.text.message.MessageKey;
import com.uxplima.uxmlib.text.message.Messages;

public record Reply(MessageKey key, List<TagResolver> values) {

    private static final MessageKey SILENT = MessageKey.of("silent", "silent");

    public Reply {
        Objects.requireNonNull(key, "key");
        values = List.copyOf(Objects.requireNonNull(values, "values"));
    }

    public static Reply of(MessageKey key, TagResolver... values) {
        return new Reply(key, List.of(values));
    }

    public static Reply silent() {
        return new Reply(SILENT, List.of());
    }

    public boolean isSilent() {
        return key == SILENT;
    }

    public TagResolver[] valuesFor(Messages messages, Audience reader) {
        Locale locale = messages.localeOf(reader);
        return values.stream()
                .map(value -> value instanceof Worded worded ? worded.in(locale, messages::expandLine) : value)
                .toArray(TagResolver[]::new);
    }
}
