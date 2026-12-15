package com.uxplima.chat.domain.filter.detect;

import java.util.Locale;
import java.util.Optional;
import java.util.Set;

import com.uxplima.chat.domain.filter.Detection;
import com.uxplima.chat.domain.filter.Detector;
import com.uxplima.chat.domain.filter.FilterContext;
import com.uxplima.chat.domain.filter.Rule;
import com.uxplima.chat.domain.filter.Similarity;

public record Duplicate(Rule rule, int lookback, double threshold, Set<String> allowed) implements Detector {

    public Duplicate {
        allowed = Set.copyOf(
                allowed.stream().map(word -> word.toLowerCase(Locale.ROOT)).toList());
    }

    @Override
    public String name() {
        return "duplicate";
    }

    @Override
    public Optional<Detection> inspect(FilterContext context) {
        String line = normal(context.text());
        if (line.isEmpty() || allowed.contains(line)) {
            return Optional.empty();
        }
        return context.ownRecent().stream()
                .limit(lookback)
                .map(Duplicate::normal)
                .filter(previous -> Similarity.of(previous, line) >= threshold)
                .findFirst()
                .map(previous -> Detection.whole(name(), rule, "said already"));
    }

    private static String normal(String text) {
        return text.toLowerCase(Locale.ROOT).replaceAll("\\s+", " ").strip();
    }
}
