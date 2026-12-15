package com.uxplima.chat.domain.filter;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

public final class FilterEngine {

    private final List<Detector> detectors;

    public FilterEngine(List<Detector> detectors) {
        this.detectors = List.copyOf(Objects.requireNonNull(detectors, "detectors"));
    }

    public static FilterEngine none() {
        return new FilterEngine(List.of());
    }

    public Verdict check(FilterContext context) {
        List<Detection> found = new ArrayList<>();
        for (Detector detector : detectors) {
            if (!detector.rule().appliesTo(context.channel())) {
                continue;
            }
            try {
                detector.inspect(context).ifPresent(found::add);
            } catch (RuntimeException broken) {
                // ignored
            }
        }
        return new Verdict(censor(context.text(), found), found);
    }

    public List<Detector> detectors() {
        return detectors;
    }

    static String censor(String text, List<Detection> found) {
        List<Cut> cuts = new ArrayList<>();
        for (Detection detection : found) {
            if (detection.action() != FilterAction.CENSOR) {
                continue;
            }
            for (Span span : detection.spans()) {
                cuts.add(new Cut(span, detection.censorWith()));
            }
        }
        cuts.sort(Comparator.comparingInt((Cut cut) -> cut.span().start()).reversed());
        StringBuilder out = new StringBuilder(text);
        int floor = Integer.MAX_VALUE;
        for (Cut cut : cuts) {
            int start = cut.span().start();
            int end = Math.min(cut.span().end(), Math.min(floor, out.length()));
            if (start >= end) {
                continue;
            }
            String with = "*".equals(cut.with()) ? "*".repeat(end - start) : cut.with();
            out.replace(start, end, with);
            floor = start;
        }
        String result = out.toString();
        for (Detection detection : found) {
            if (detection.action() == FilterAction.CENSOR && detection.rewrite() != Rewrite.NONE) {
                result = detection.rewrite().apply(result);
            }
        }
        return result;
    }

    private record Cut(Span span, String with) {}
}
