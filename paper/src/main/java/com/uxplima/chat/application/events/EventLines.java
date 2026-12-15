package com.uxplima.chat.application.events;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

public record EventLines(String fallback, Map<String, String> byGroup, Map<String, String> byCause) {

    public EventLines {
        Objects.requireNonNull(fallback, "fallback");
        byGroup = Map.copyOf(byGroup);
        byCause = Map.copyOf(byCause);
    }

    public static EventLines silent() {
        return new EventLines("", Map.of(), Map.of());
    }

    public Optional<String> pick(List<String> groups, Optional<String> cause) {
        for (String group : groups) {
            String line = byGroup.get(group.toLowerCase(Locale.ROOT));
            if (line != null) {
                return line.isBlank() ? Optional.empty() : Optional.of(line);
            }
        }
        if (cause.isPresent()) {
            String line = byCause.get(cause.get().toLowerCase(Locale.ROOT));
            if (line != null) {
                return line.isBlank() ? Optional.empty() : Optional.of(line);
            }
        }
        return fallback.isBlank() ? Optional.empty() : Optional.of(fallback);
    }
}
