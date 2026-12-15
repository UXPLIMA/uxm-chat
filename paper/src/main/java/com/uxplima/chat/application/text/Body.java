package com.uxplima.chat.application.text;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

public record Body(String source, List<TagResolver> resolvers, String plain) {

    public Body {
        Objects.requireNonNull(source, "source");
        resolvers = List.copyOf(Objects.requireNonNull(resolvers, "resolvers"));
        Objects.requireNonNull(plain, "plain");
    }

    public static Body of(String raw, List<Insert> inserts, ColourCodes.Allowed allowed) {
        List<Insert> sorted = new ArrayList<>(inserts);
        sorted.sort(Comparator.comparingInt(Insert::start));
        StringBuilder source = new StringBuilder();
        StringBuilder plain = new StringBuilder();
        List<TagResolver> resolvers = new ArrayList<>();
        int at = 0;
        for (Insert insert : sorted) {
            if (insert.start() < at || insert.end() > raw.length()) {
                continue;
            }
            String between = raw.substring(at, insert.start());
            source.append(ColourCodes.source(between, allowed));
            plain.append(ColourCodes.strip(between));
            source.append(insert.source());
            plain.append(insert.plain());
            if (insert.resolver() != null) {
                resolvers.add(insert.resolver());
            }
            at = insert.end();
        }
        String rest = raw.substring(at);
        source.append(ColourCodes.source(rest, allowed));
        plain.append(ColourCodes.strip(rest));
        return new Body(source.toString(), resolvers, plain.toString());
    }

    public Body with(TagResolver resolver) {
        List<TagResolver> more = new ArrayList<>(resolvers);
        more.add(resolver);
        return new Body(source, more, plain);
    }

    public Body styled(String open, String close) {
        return new Body(open + source + close, resolvers, plain);
    }
}
