package com.uxplima.chat.domain.filter;

import java.util.List;
import java.util.Objects;

public record Detection(
        String detector,
        FilterAction action,
        List<Span> spans,
        int points,
        String reason,
        String censorWith,
        Rewrite rewrite) {

    public Detection {
        Objects.requireNonNull(detector, "detector");
        Objects.requireNonNull(action, "action");
        spans = List.copyOf(Objects.requireNonNull(spans, "spans"));
        Objects.requireNonNull(reason, "reason");
        Objects.requireNonNull(censorWith, "censorWith");
        Objects.requireNonNull(rewrite, "rewrite");
        if (points < 0) {
            throw new IllegalArgumentException("points are not negative");
        }
    }

    public static Detection whole(String detector, Rule rule, String reason) {
        return new Detection(detector, rule.action(), List.of(), rule.points(), reason, "*", Rewrite.NONE);
    }

    public static Detection spans(String detector, Rule rule, List<Span> spans, String reason) {
        return new Detection(detector, rule.action(), spans, rule.points(), reason, rule.censorWith(), Rewrite.NONE);
    }
}
