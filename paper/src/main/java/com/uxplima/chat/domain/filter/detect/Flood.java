package com.uxplima.chat.domain.filter.detect;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import com.uxplima.chat.domain.filter.Detection;
import com.uxplima.chat.domain.filter.Detector;
import com.uxplima.chat.domain.filter.FilterContext;
import com.uxplima.chat.domain.filter.Rewrite;
import com.uxplima.chat.domain.filter.Rule;
import com.uxplima.chat.domain.filter.Span;

public record Flood(Rule rule, int maxRun) implements Detector {

    @Override
    public String name() {
        return "flood";
    }

    @Override
    public Optional<Detection> inspect(FilterContext context) {
        String text = context.text();
        List<Span> runs = new ArrayList<>();
        int start = 0;
        for (int at = 1; at <= text.length(); at++) {
            if (at == text.length() || text.charAt(at) != text.charAt(start)) {
                if (at - start > maxRun && !Character.isWhitespace(text.charAt(start))) {
                    runs.add(new Span(start + maxRun, at));
                }
                start = at;
            }
        }
        if (runs.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(
                new Detection(name(), rule.action(), runs, rule.points(), "character flood", "", Rewrite.NONE));
    }
}
