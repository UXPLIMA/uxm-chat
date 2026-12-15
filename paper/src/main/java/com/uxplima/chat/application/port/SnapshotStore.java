package com.uxplima.chat.application.port;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.chat.domain.snapshot.Snapshot;

public interface SnapshotStore {

    void save(Snapshot snapshot);

    Optional<Snapshot> find(UUID id);

    void purge(Instant now);
}
