package com.uxplima.chat.application.chat;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.function.UnaryOperator;

import net.kyori.adventure.text.Component;

public final class Drawings {

    public record Drawn(Component java, Component bedrock) {

        public Drawn {
            Objects.requireNonNull(java, "java");
            Objects.requireNonNull(bedrock, "bedrock");
        }

        public Component forClient(boolean bedrockClient) {
            return bedrockClient ? bedrock : java;
        }
    }

    private final Locale fallback;
    private final Function<Locale, Drawn> draw;
    private final Map<Locale, Drawn> done = new ConcurrentHashMap<>();

    private Drawings(Locale fallback, Function<Locale, Drawn> draw) {
        this.fallback = Objects.requireNonNull(fallback, "fallback");
        this.draw = Objects.requireNonNull(draw, "draw");
    }

    public static Drawings perLanguage(Locale fallback, Function<Locale, Drawn> draw) {
        return new Drawings(fallback, draw);
    }

    public static Drawings same(Drawn drawn) {
        Objects.requireNonNull(drawn, "drawn");
        return new Drawings(Locale.ROOT, locale -> drawn);
    }

    public static Drawings received(Drawn fallback, Map<String, Drawn> byLanguage) {
        Objects.requireNonNull(fallback, "fallback");
        Map<String, Drawn> copy = Map.copyOf(byLanguage);
        return new Drawings(Locale.ROOT, locale -> {
            if (locale.equals(Locale.ROOT)) {
                return fallback;
            }
            Drawn exact = copy.get(locale.toLanguageTag());
            if (exact != null) {
                return exact;
            }
            return copy.getOrDefault(locale.getLanguage(), fallback);
        });
    }

    public Drawn in(Locale locale) {
        Objects.requireNonNull(locale, "locale");
        return done.computeIfAbsent(locale, draw);
    }

    public Drawn fallback() {
        return in(fallback);
    }

    public Map<String, Drawn> all(Set<Locale> languages) {
        Map<String, Drawn> out = new LinkedHashMap<>();
        for (Locale language : languages) {
            out.put(language.toLanguageTag(), in(language));
        }
        return out;
    }

    public Drawings map(UnaryOperator<Drawn> change) {
        Objects.requireNonNull(change, "change");
        return new Drawings(fallback, locale -> change.apply(in(locale)));
    }
}
