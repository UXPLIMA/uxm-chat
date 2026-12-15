package com.uxplima.chat.domain.filter;

import java.util.List;
import java.util.Objects;

public record Verdict(String text, List<Detection> detections) {

    public Verdict {
        Objects.requireNonNull(text, "text");
        detections = List.copyOf(Objects.requireNonNull(detections, "detections"));
    }

    public static Verdict clean(String text) {
        return new Verdict(text, List.of());
    }

    public boolean blocked() {
        return has(FilterAction.BLOCK);
    }

    public boolean shadowed() {
        return !blocked() && has(FilterAction.SHADOW);
    }

    public boolean notifiesStaff() {
        return has(FilterAction.NOTIFY) || blocked() || shadowed();
    }

    public int points() {
        return detections.stream().mapToInt(Detection::points).sum();
    }

    public Detection firstBlock() {
        return detections.stream()
                .filter(detection -> detection.action() == FilterAction.BLOCK)
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("the line is not blocked"));
    }

    private boolean has(FilterAction action) {
        return detections.stream().anyMatch(detection -> detection.action() == action);
    }
}
