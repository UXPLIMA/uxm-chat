package com.uxplima.chat.domain.filter;

public record Span(int start, int end) {

    public Span {
        if (start < 0 || end < start) {
            throw new IllegalArgumentException("a span runs forward from zero, got " + start + " to " + end);
        }
    }
}
