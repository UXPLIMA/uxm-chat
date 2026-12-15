package com.uxplima.chat.domain.filter.detect;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.uxplima.chat.domain.filter.Detection;
import com.uxplima.chat.domain.filter.Detector;
import com.uxplima.chat.domain.filter.FilterContext;
import com.uxplima.chat.domain.filter.Folding;
import com.uxplima.chat.domain.filter.Rule;
import com.uxplima.chat.domain.filter.Similarity;
import com.uxplima.chat.domain.filter.Span;

public final class Swear implements Detector {

    private static final int PIECE = 4;

    private record Listed(String folded, boolean special) {}

    private final Rule rule;
    private final List<Listed> words;
    private final List<Pattern> patterns;
    private final Set<String> allowed;
    private final boolean fuzzy;
    private final boolean reversed;
    private final int splitLines;

    public Swear(
            Rule rule,
            Set<String> words,
            List<Pattern> patterns,
            Set<String> allowed,
            boolean fuzzy,
            boolean reversed,
            int splitLines) {
        this.rule = Objects.requireNonNull(rule, "rule");
        this.words = words.stream()
                .map(word -> word.toLowerCase(Locale.ROOT).strip())
                .map(word -> new Listed(Folding.word(word), Folding.special(word)))
                .filter(listed -> !listed.folded().isEmpty())
                .distinct()
                .toList();
        this.patterns = List.copyOf(patterns);
        this.allowed = Set.copyOf(
                allowed.stream().map(word -> word.toLowerCase(Locale.ROOT)).toList());
        this.fuzzy = fuzzy;
        this.reversed = reversed;
        this.splitLines = splitLines;
    }

    @Override
    public String name() {
        return "swear";
    }

    @Override
    public Rule rule() {
        return rule;
    }

    @Override
    public Optional<Detection> inspect(FilterContext context) {
        String text = context.text();
        List<Folding.Word> line = Folding.words(text);
        List<Span> found = new ArrayList<>();
        boolean backwards = false;
        for (Folding.Word word : line) {
            if (allowed.contains(text.substring(word.start(), word.end()).toLowerCase(Locale.ROOT))) {
                continue;
            }
            if (matches(word, word.folded())) {
                found.add(new Span(word.start(), word.end()));
            } else if (reversed && reversedMatch(word)) {
                backwards = true;
            }
        }
        if (found.isEmpty() && backwards) {
            return Optional.of(Detection.whole(name(), rule, "reversed word"));
        }
        if (found.isEmpty() && splitOverLines(line, context.ownRecent())) {
            return Optional.of(Detection.whole(name(), rule, "word split over lines"));
        }
        String lower = lowerKeepingLength(text);
        for (Pattern pattern : patterns) {
            Matcher matcher = pattern.matcher(new Deadline(lower, 50));
            while (matcher.find()) {
                found.add(new Span(matcher.start(), matcher.end()));
            }
        }
        return found.isEmpty() ? Optional.empty() : Optional.of(Detection.spans(name(), rule, found, "language"));
    }

    private boolean matches(Folding.Word word, String folded) {
        for (Listed listed : words) {
            String target = listed.folded();
            if (listed.special() && !word.special()) {
                continue;
            }
            if (folded.equals(target)) {
                return true;
            }
            if (target.length() > PIECE && folded.contains(target)) {
                return true;
            }
            if (fuzzy
                    && target.length() >= 7
                    && Math.abs(folded.length() - target.length()) <= 1
                    && Similarity.distance(folded, target) == 1) {
                return true;
            }
        }
        return false;
    }

    private boolean reversedMatch(Folding.Word word) {
        String back = new StringBuilder(word.folded()).reverse().toString();
        for (Listed listed : words) {
            String target = listed.folded();
            if (target.length() >= PIECE && back.equals(target) && (!listed.special() || word.special())) {
                return true;
            }
        }
        return false;
    }

    private boolean splitOverLines(List<Folding.Word> line, List<String> ownRecent) {
        if (splitLines <= 0 || line.size() != 1 || line.getFirst().folded().length() > PIECE) {
            return false;
        }
        String joined = line.getFirst().folded();
        boolean special = line.getFirst().special();
        for (String previous : ownRecent.stream().limit(splitLines).toList()) {
            List<Folding.Word> before = Folding.words(previous);
            if (before.size() != 1 || before.getFirst().folded().length() > PIECE) {
                return false;
            }
            joined = before.getFirst().folded() + joined;
            special |= before.getFirst().special();
            if (matches(new Folding.Word(joined, 0, 0, special), joined)) {
                return true;
            }
        }
        return false;
    }

    private static String lowerKeepingLength(String text) {
        StringBuilder lower = new StringBuilder(text.length());
        for (int at = 0; at < text.length(); at++) {
            lower.append(Character.toLowerCase(text.charAt(at)));
        }
        return lower.toString();
    }

    private record Deadline(String text, long endsAt) implements CharSequence {

        Deadline(String text, int millis) {
            this(text, System.nanoTime() + millis * 1_000_000L);
        }

        @Override
        public int length() {
            return text.length();
        }

        @Override
        public char charAt(int index) {
            if (System.nanoTime() > endsAt) {
                throw new IllegalStateException("a filter pattern ran too long");
            }
            return text.charAt(index);
        }

        @Override
        public CharSequence subSequence(int start, int end) {
            return new Deadline(text.substring(start, end), endsAt);
        }

        @Override
        public String toString() {
            return text;
        }
    }
}
