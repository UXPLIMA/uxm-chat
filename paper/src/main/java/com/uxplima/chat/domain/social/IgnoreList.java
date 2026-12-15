package com.uxplima.chat.domain.social;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

public record IgnoreList(UUID owner, Map<UUID, IgnoreMode> ignored) {

    public IgnoreList {
        Objects.requireNonNull(owner, "owner");
        ignored = Map.copyOf(Objects.requireNonNull(ignored, "ignored"));
    }

    public static IgnoreList empty(UUID owner) {
        return new IgnoreList(owner, Map.of());
    }

    public boolean hides(UUID other, IgnoreMode what) {
        IgnoreMode mode = ignored.get(other);
        return mode != null && mode.covers(what);
    }

    public IgnoreList ignore(UUID other, IgnoreMode mode) {
        if (other.equals(owner)) {
            throw new IllegalArgumentException("a player cannot ignore themselves");
        }
        Map<UUID, IgnoreMode> next = new HashMap<>(ignored);
        next.put(other, mode);
        return new IgnoreList(owner, next);
    }

    public IgnoreList unignore(UUID other) {
        Map<UUID, IgnoreMode> next = new HashMap<>(ignored);
        next.remove(other);
        return new IgnoreList(owner, next);
    }
}
