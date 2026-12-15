package com.uxplima.chat.domain.account;

import java.time.Instant;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

public record NameRecord(UUID id, String name, AccountKind kind, Instant lastSeen, String server) {

    public NameRecord {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(lastSeen, "lastSeen");
        Objects.requireNonNull(server, "server");
        if (name.isBlank()) {
            throw new IllegalArgumentException("a name is not blank");
        }
    }

    public String key() {
        return keyOf(name);
    }

    public static String keyOf(String name) {
        return name.toLowerCase(Locale.ROOT);
    }
}
