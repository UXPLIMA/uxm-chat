package com.uxplima.chat.domain.announce;

import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.Set;

public record Announcement(
        String id,
        List<String> lines,
        Set<Surface> surfaces,
        String sound,
        String permission,
        List<String> worlds,
        int minOnline,
        Duration minPlaytime,
        boolean oncePerSession,
        boolean centred,
        boolean enabled,
        String condition) {

    public Announcement {
        Objects.requireNonNull(id, "id");
        lines = List.copyOf(lines);
        surfaces = Set.copyOf(surfaces);
        Objects.requireNonNull(sound, "sound");
        Objects.requireNonNull(permission, "permission");
        worlds = List.copyOf(worlds);
        Objects.requireNonNull(minPlaytime, "minPlaytime");
        Objects.requireNonNull(condition, "condition");
        if (lines.isEmpty()) {
            throw new IllegalArgumentException("announcement " + id + " has no line");
        }
    }

    public Gate gate() {
        return Gate.parse(condition);
    }
}
