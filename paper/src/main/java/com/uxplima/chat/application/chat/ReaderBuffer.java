package com.uxplima.chat.application.chat;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import net.kyori.adventure.text.Component;

import com.uxplima.chat.domain.line.LineId;
import org.jspecify.annotations.Nullable;

public final class ReaderBuffer {

    private static final int SIZE = 100;
    private static final int OWN = 50;

    private final Map<UUID, List<Entry>> byReader = new ConcurrentHashMap<>();

    public record Entry(@Nullable LineId id, @Nullable UUID sender, String senderName, String plain, Component drawn) {}

    public void add(UUID reader, Entry entry) {
        byReader.merge(reader, List.of(entry), (lines, unused) -> with(lines, entry));
    }

    private static List<Entry> with(List<Entry> lines, Entry entry) {
        boolean own = entry.id() == null;
        List<Entry> next = new ArrayList<>(lines);
        next.add(entry);
        if (next.stream().filter(line -> (line.id() == null) == own).count() > (own ? OWN : SIZE)) {
            for (int at = 0; at < next.size(); at++) {
                if ((next.get(at).id() == null) == own) {
                    next.remove(at);
                    break;
                }
            }
        }
        return List.copyOf(next);
    }

    public void addOwn(UUID reader, Component drawn) {
        add(reader, new Entry(null, null, "", "", drawn));
    }

    public record Removal(List<Component> gone, List<Component> left) {}

    public Map<UUID, Removal> remove(LineId id) {
        Map<UUID, Removal> touched = new HashMap<>();
        for (UUID reader : byReader.keySet()) {
            byReader.computeIfPresent(reader, (key, lines) -> {
                if (lines.stream().noneMatch(entry -> id.equals(entry.id()))) {
                    return lines;
                }
                List<Entry> left =
                        lines.stream().filter(entry -> !id.equals(entry.id())).toList();
                List<Component> gone = lines.stream()
                        .filter(entry -> id.equals(entry.id()))
                        .map(Entry::drawn)
                        .toList();
                touched.put(
                        reader,
                        new Removal(gone, left.stream().map(Entry::drawn).toList()));
                return left;
            });
        }
        return touched;
    }

    public Optional<Entry> find(UUID reader, LineId id) {
        return byReader.getOrDefault(reader, List.of()).stream()
                .filter(entry -> id.equals(entry.id()))
                .findFirst();
    }

    public List<Entry> recent(UUID reader, int count) {
        return byReader.getOrDefault(reader, List.of()).reversed().stream()
                .filter(entry -> entry.id() != null
                        && entry.sender() != null
                        && !entry.sender().equals(reader))
                .limit(count)
                .toList();
    }

    public List<Component> all(UUID reader) {
        return byReader.getOrDefault(reader, List.of()).stream()
                .map(Entry::drawn)
                .toList();
    }

    public void clear(UUID reader) {
        byReader.remove(reader);
    }
}
