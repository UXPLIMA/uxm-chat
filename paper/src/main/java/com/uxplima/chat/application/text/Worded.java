package com.uxplima.chat.application.text;

import java.util.Locale;
import java.util.Objects;

import net.kyori.adventure.text.minimessage.Context;
import net.kyori.adventure.text.minimessage.ParsingException;
import net.kyori.adventure.text.minimessage.tag.Tag;
import net.kyori.adventure.text.minimessage.tag.resolver.ArgumentQueue;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

import com.uxplima.uxmlib.text.Text;
import org.jspecify.annotations.Nullable;

public record Worded(String name, String text) implements TagResolver {

    public Worded {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(text, "text");
    }

    public TagResolver in(Locale locale, Words words) {
        return Text.parsed(name, words.in(locale, text).strip());
    }

    @Override
    public @Nullable Tag resolve(String asked, ArgumentQueue arguments, Context context) throws ParsingException {
        return Text.parsed(name, text.strip()).resolve(asked, arguments, context);
    }

    @Override
    public boolean has(String asked) {
        return name.equals(asked);
    }
}
