package com.uxplima.chat.domain.game;

import java.util.List;
import java.util.Map;
import java.util.Objects;

public record Trivia(Map<String, String> questions, List<String> answers) {

    public Trivia {
        questions = Map.copyOf(questions);
        answers = List.copyOf(answers);
        Objects.requireNonNull(questions, "questions");
        if (questions.isEmpty() || answers.isEmpty()) {
            throw new IllegalArgumentException("a trivia question needs a question and an answer");
        }
    }
}
