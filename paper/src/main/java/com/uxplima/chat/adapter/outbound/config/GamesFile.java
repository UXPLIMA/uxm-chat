package com.uxplima.chat.adapter.outbound.config;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.random.RandomGenerator;
import java.util.stream.Stream;

import com.uxplima.chat.application.game.ChatGames;
import com.uxplima.chat.domain.game.GameKind;
import com.uxplima.chat.domain.game.RoundMaker;
import com.uxplima.chat.domain.game.Trivia;
import com.uxplima.uxmlib.config.HoconConfig;

public final class GamesFile {

    public record Read(ChatGames.Settings settings, RoundMaker maker, String hostServer, List<String> problems) {}

    private GamesFile() {}

    public static Read read(HoconConfig config, Path folder) {
        List<String> problems = new ArrayList<>();
        List<GameKind> kinds = new ArrayList<>();
        for (String name : config.getList("kinds", String.class)) {
            try {
                kinds.add(GameKind.valueOf(name.toUpperCase(Locale.ROOT).replace('-', '_')));
            } catch (IllegalArgumentException unknown) {
                problems.add("games.conf: there is no game kind " + name);
            }
        }
        if (kinds.isEmpty()) {
            kinds.addAll(List.of(GameKind.values()));
        }
        Map<String, List<String>> words = new LinkedHashMap<>();
        Path wordFolder = folder.resolve(ChatFiles.GAME_WORDS);
        for (String file : ChatFiles.wordFiles(wordFolder)) {
            words.put(language(file), lines(wordFolder.resolve(file), problems));
        }
        List<Trivia> trivia = trivia(folder.resolve(ChatFiles.TRIVIA), problems);
        ChatGames.Settings settings = new ChatGames.Settings(
                Duration.ofSeconds(Math.max(30, config.getInt("every-seconds", 300))),
                Duration.ofSeconds(Math.max(5, config.getInt("answer-seconds", 30))),
                Math.max(0, config.getInt("min-online", 2)),
                config.getBoolean("host", true),
                config.getBoolean("network", false),
                kinds,
                config.getList("rewards", String.class));
        RoundMaker maker = new RoundMaker(words, trivia, RandomGenerator.getDefault());
        return new Read(settings, maker, config.getString("host-server", ""), problems);
    }

    private static String language(String file) {
        return file.substring(0, file.lastIndexOf('.')).toLowerCase(Locale.ROOT);
    }

    private static List<String> lines(Path file, List<String> problems) {
        try {
            return Files.readAllLines(file, StandardCharsets.UTF_8).stream()
                    .map(String::strip)
                    .filter(line -> !line.isEmpty() && !line.startsWith("#"))
                    .toList();
        } catch (IOException unreadable) {
            problems.add(file.getFileName() + ": " + unreadable.getMessage());
            return List.of();
        }
    }

    private static List<Trivia> trivia(Path folder, List<String> problems) {
        Map<String, Map<String, String>> questions = new LinkedHashMap<>();
        Map<String, Set<String>> answers = new LinkedHashMap<>();
        if (Files.isDirectory(folder)) {
            try (Stream<Path> files = Files.list(folder)) {
                for (Path file : files.filter(
                                each -> each.getFileName().toString().endsWith(".conf"))
                        .sorted()
                        .toList()) {
                    String language = language(file.getFileName().toString());
                    HoconConfig.load(file).root().childrenMap().forEach((id, node) -> {
                        String key = String.valueOf(id);
                        String question = Nodes.text(node, "question", "");
                        if (!question.isBlank()) {
                            questions
                                    .computeIfAbsent(key, k -> new LinkedHashMap<>())
                                    .put(language, question);
                        }
                        answers.computeIfAbsent(key, k -> new LinkedHashSet<>()).addAll(Nodes.texts(node, "answers"));
                    });
                }
            } catch (IOException unreadable) {
                problems.add(folder.getFileName() + ": " + unreadable.getMessage());
            }
        }
        List<Trivia> bank = new ArrayList<>();
        answers.forEach((id, said) -> {
            try {
                bank.add(new Trivia(questions.getOrDefault(id, Map.of()), List.copyOf(said)));
            } catch (IllegalArgumentException broken) {
                problems.add("trivia question " + id + " is skipped: " + broken.getMessage());
            }
        });
        return bank;
    }
}
