package com.uxplima.chat.domain.game;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.random.RandomGenerator;

public final class RoundMaker {

    private static final String CODE_LETTERS = "abcdefghjkmnpqrstuvwxyz23456789";

    private final Map<String, List<String>> words;
    private final List<Trivia> trivia;
    private final RandomGenerator random;

    public RoundMaker(Map<String, List<String>> words, List<Trivia> trivia, RandomGenerator random) {
        this.words = Map.copyOf(words);
        this.trivia = List.copyOf(trivia);
        this.random = Objects.requireNonNull(random, "random");
    }

    public boolean can(GameKind kind) {
        return switch (kind) {
            case TRIVIA -> !trivia.isEmpty();
            case UNSCRAMBLE, FILL_BLANK, REVERSED -> words.values().stream().anyMatch(list -> !list.isEmpty());
            default -> true;
        };
    }

    public Round make(GameKind kind, Instant until, boolean network) {
        UUID id = UUID.randomUUID();
        return switch (kind) {
            case MATH -> math(id, until, network);
            case TRIVIA -> {
                Trivia question = trivia.get(random.nextInt(trivia.size()));
                yield new Round(id, kind, question.questions(), Set.copyOf(question.answers()), until, network);
            }
            case FIRST_TO_TYPE -> {
                String code = code(8);
                yield new Round(id, kind, Map.of("en", code), Set.of(code), until, network);
            }
            case REACTION -> {
                String token = code(12);
                yield new Round(id, kind, Map.of("en", token), Set.of(token), until, network);
            }
            case UNSCRAMBLE, FILL_BLANK, REVERSED -> fromWords(id, kind, until, network);
        };
    }

    private Round math(UUID id, Instant until, boolean network) {
        int left = 2 + random.nextInt(49);
        int right = 2 + random.nextInt(49);
        int operator = random.nextInt(3);
        String sign = operator == 0 ? "+" : operator == 1 ? "-" : "x";
        if (operator == 2) {
            right = 2 + random.nextInt(11);
        }
        int result = operator == 0 ? left + right : operator == 1 ? left - right : left * right;
        return new Round(
                id,
                GameKind.MATH,
                Map.of("en", left + " " + sign + " " + right),
                Set.of(Integer.toString(result)),
                until,
                network);
    }

    private Round fromWords(UUID id, GameKind kind, Instant until, boolean network) {
        Map<String, String> prompts = new HashMap<>();
        List<String> answers = new ArrayList<>();
        words.forEach((language, list) -> {
            if (list.isEmpty()) {
                return;
            }
            String word = list.get(random.nextInt(list.size()));
            answers.add(word);
            prompts.put(
                    language,
                    switch (kind) {
                        case UNSCRAMBLE -> scramble(word);
                        case REVERSED -> new StringBuilder(word).reverse().toString();
                        default -> blanks(word);
                    });
        });
        return new Round(id, kind, prompts, Set.copyOf(answers), until, network);
    }

    private String scramble(String word) {
        List<Integer> points = new ArrayList<>(word.codePoints().boxed().toList());
        for (int attempt = 0; attempt < 5; attempt++) {
            Collections.shuffle(points, new java.util.Random(random.nextLong()));
            StringBuilder out = new StringBuilder();
            points.forEach(out::appendCodePoint);
            if (!out.toString().equals(word) || points.size() < 2) {
                return out.toString();
            }
        }
        return new StringBuilder(word).reverse().toString();
    }

    private String blanks(String word) {
        StringBuilder out = new StringBuilder();
        int[] points = word.codePoints().toArray();
        for (int index = 0; index < points.length; index++) {
            boolean keep = index == 0 || points[index] == ' ' || random.nextInt(3) == 0;
            out.append(keep ? new String(Character.toChars(points[index])) : "_");
        }
        return out.toString();
    }

    private String code(int length) {
        StringBuilder out = new StringBuilder();
        for (int index = 0; index < length; index++) {
            out.append(CODE_LETTERS.charAt(random.nextInt(CODE_LETTERS.length())));
        }
        return out.toString();
    }
}
