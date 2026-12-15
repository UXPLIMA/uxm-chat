package com.uxplima.chat.application.chat;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReference;

public final class History {

    private static final int OWN = 10;
    private static final int SERVER = 30;

    private final Map<UUID, List<Said>> own = new ConcurrentHashMap<>();
    private final AtomicReference<List<Said>> server = new AtomicReference<>(List.of());

    private record Said(UUID speaker, String text, Instant at) {}

    public void add(UUID speaker, String text, Instant at) {
        Said said = new Said(speaker, text, at);
        own.merge(speaker, List.of(said), (mine, unused) -> Recent.with(mine, said, OWN));
        server.updateAndGet(lines -> Recent.with(lines, said, SERVER));
    }

    public List<String> ownTexts(UUID speaker) {
        return Recent.newestFirst(own.getOrDefault(speaker, List.of())).stream()
                .map(Said::text)
                .toList();
    }

    public List<Instant> ownTimes(UUID speaker) {
        return Recent.newestFirst(own.getOrDefault(speaker, List.of())).stream()
                .map(Said::at)
                .toList();
    }

    public List<String> othersTexts(UUID speaker) {
        return Recent.newestFirst(Objects.requireNonNull(server.get(), "server")).stream()
                .filter(said -> !said.speaker().equals(speaker))
                .map(Said::text)
                .toList();
    }

    public void forget(UUID speaker) {
        own.remove(speaker);
    }
}
