package com.uxplima.chat.domain.game;

import java.text.Normalizer;
import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

public record Round(
        UUID id, GameKind kind, Map<String, String> prompts, Set<String> answers, Instant until, boolean network) {

    public Round {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(kind, "kind");
        prompts = Map.copyOf(prompts);
        answers = answers.stream().map(Round::normal).collect(Collectors.toUnmodifiableSet());
        Objects.requireNonNull(until, "until");
        if (prompts.isEmpty() || answers.isEmpty()) {
            throw new IllegalArgumentException("a round needs a prompt and an answer");
        }
    }

    public boolean answeredBy(String typed) {
        return answers.contains(normal(typed));
    }

    public String prompt(String language) {
        String exact = prompts.get(language);
        if (exact != null) {
            return exact;
        }
        String english = prompts.get("en");
        return english != null ? english : prompts.values().iterator().next();
    }

    public String anyAnswer() {
        return answers.iterator().next();
    }

    public static String normal(String text) {
        String folded = Normalizer.normalize(text.strip(), Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return folded.toLowerCase(Locale.ROOT).replace('ı', 'i');
    }
}
