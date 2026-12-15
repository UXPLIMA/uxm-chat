package com.uxplima.chat.domain.filter.detect;

import java.util.Locale;
import java.util.Optional;

import com.uxplima.chat.domain.filter.Detection;
import com.uxplima.chat.domain.filter.Detector;
import com.uxplima.chat.domain.filter.FilterContext;
import com.uxplima.chat.domain.filter.Rule;
import com.uxplima.chat.domain.filter.Similarity;

public record Parrot(Rule rule, int minLength, double threshold) implements Detector {

    @Override
    public String name() {
        return "parrot";
    }

    @Override
    public Optional<Detection> inspect(FilterContext context) {
        String line = context.text().toLowerCase(Locale.ROOT).strip();
        if (line.length() < minLength) {
            return Optional.empty();
        }
        return context.othersRecent().stream()
                .map(other -> other.toLowerCase(Locale.ROOT).strip())
                .filter(other -> Similarity.of(other, line) >= threshold)
                .findFirst()
                .map(other -> Detection.whole(name(), rule, "copied"));
    }
}
