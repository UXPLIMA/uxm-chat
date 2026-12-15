package com.uxplima.chat.application.snapshot;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.function.Supplier;

import com.uxplima.chat.application.port.SnapshotStore;
import com.uxplima.chat.domain.snapshot.Snapshot;
import com.uxplima.chat.domain.snapshot.SnapshotKind;

public final class Snapshots {

    private static final Duration REUSE = Duration.ofSeconds(10);

    private final SnapshotStore store;
    private final Supplier<Duration> keep;
    private final Consumer<Runnable> async;
    private final Clock clock;
    private final Map<UUID, Snapshot> recent = new ConcurrentHashMap<>();

    public Snapshots(SnapshotStore store, Supplier<Duration> keep, Consumer<Runnable> async, Clock clock) {
        this.store = Objects.requireNonNull(store, "store");
        this.keep = Objects.requireNonNull(keep, "keep");
        this.async = Objects.requireNonNull(async, "async");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public Snapshot take(UUID owner, String ownerName, SnapshotKind kind, Supplier<String> body) {
        Instant now = clock.instant();
        recent.values().removeIf(snapshot -> snapshot.expired(now));
        Instant reuseAfter = now.plus(keep.get()).minus(REUSE);
        Optional<Snapshot> fresh = recent.values().stream()
                .filter(snapshot -> snapshot.owner().equals(owner)
                        && snapshot.kind() == kind
                        && snapshot.expires().isAfter(reuseAfter))
                .findFirst();
        if (fresh.isPresent()) {
            return fresh.get();
        }
        Snapshot made = new Snapshot(UUID.randomUUID(), owner, ownerName, kind, body.get(), now.plus(keep.get()));
        recent.put(made.id(), made);
        async.accept(() -> store.save(made));
        return made;
    }

    public Optional<Snapshot> find(UUID id) {
        Instant now = clock.instant();
        Snapshot here = recent.get(id);
        if (here != null) {
            return here.expired(now) ? Optional.empty() : Optional.of(here);
        }
        return store.find(id).filter(snapshot -> !snapshot.expired(now));
    }

    public void purge() {
        Instant now = clock.instant();
        recent.values().removeIf(snapshot -> snapshot.expired(now));
        store.purge(now);
    }
}
