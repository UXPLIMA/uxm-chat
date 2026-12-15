package com.uxplima.chat.domain.filter.detect;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import com.uxplima.chat.domain.filter.Detection;
import com.uxplima.chat.domain.filter.Detector;
import com.uxplima.chat.domain.filter.FilterContext;
import com.uxplima.chat.domain.filter.Rule;

public record Repeat(Rule rule, int maxRepeats, Set<String> allowed) implements Detector {

    public Repeat {
        allowed = Set.copyOf(
                allowed.stream().map(word -> word.toLowerCase(Locale.ROOT)).toList());
    }

    @Override
    public String name() {
        return "repeat";
    }

    @Override
    public Optional<Detection> inspect(FilterContext context) {
        Map<String, Integer> counts = new HashMap<>();
        for (String word : context.text().toLowerCase(Locale.ROOT).split("\\s+", -1)) {
            if (word.isBlank() || allowed.contains(word)) {
                continue;
            }
            if (counts.merge(word, 1, Integer::sum) > maxRepeats) {
                return Optional.of(Detection.whole(name(), rule, "repeated word"));
            }
        }
        return Optional.empty();
    }
}
