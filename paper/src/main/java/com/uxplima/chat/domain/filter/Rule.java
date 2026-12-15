package com.uxplima.chat.domain.filter;

import java.util.Objects;
import java.util.Set;

public record Rule(FilterAction action, int points, Set<String> channels, String censorWith) {

    public Rule {
        Objects.requireNonNull(action, "action");
        channels = Set.copyOf(Objects.requireNonNull(channels, "channels"));
        Objects.requireNonNull(censorWith, "censorWith");
        if (points < 0) {
            throw new IllegalArgumentException("points are not negative");
        }
    }

    public static Rule of(FilterAction action, int points) {
        return new Rule(action, points, Set.of(), "*");
    }

    public boolean appliesTo(String channel) {
        return channels.isEmpty() || channels.contains(channel);
    }
}
