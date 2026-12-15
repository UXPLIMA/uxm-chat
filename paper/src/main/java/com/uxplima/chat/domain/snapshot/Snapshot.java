package com.uxplima.chat.domain.snapshot;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record Snapshot(UUID id, UUID owner, String ownerName, SnapshotKind kind, String body, Instant expires) {

    public Snapshot {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(ownerName, "ownerName");
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(body, "body");
        Objects.requireNonNull(expires, "expires");
    }

    public boolean expired(Instant now) {
        return !now.isBefore(expires);
    }
}
