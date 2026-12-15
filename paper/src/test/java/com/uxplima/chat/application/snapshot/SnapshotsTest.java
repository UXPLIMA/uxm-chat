package com.uxplima.chat.application.snapshot;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.uxplima.chat.application.port.SnapshotStore;
import com.uxplima.chat.domain.snapshot.Snapshot;
import com.uxplima.chat.domain.snapshot.SnapshotKind;
import org.junit.jupiter.api.Test;

class SnapshotsTest {

    private static final UUID ALEX = UUID.fromString("00000000-0000-0000-0000-00000000000a");

    private static final class Hand extends Clock {

        private Instant now = Instant.parse("2026-10-29T12:00:00Z");

        void advance(Duration by) {
            now = now.plus(by);
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now;
        }
    }

    private static final class Store implements SnapshotStore {

        final Map<UUID, Snapshot> rows = new ConcurrentHashMap<>();
        final List<Snapshot> saved = new ArrayList<>();

        @Override
        public void save(Snapshot snapshot) {
            saved.add(snapshot);
            rows.put(snapshot.id(), snapshot);
        }

        @Override
        public Optional<Snapshot> find(UUID id) {
            return Optional.ofNullable(rows.get(id));
        }

        @Override
        public void purge(Instant now) {
            rows.values().removeIf(snapshot -> snapshot.expired(now));
        }
    }

    private final Hand clock = new Hand();
    private final Store store = new Store();

    private Snapshots snapshots() {
        return new Snapshots(store, () -> Duration.ofMinutes(30), Runnable::run, clock);
    }

    @Test
    void showingTheSameKindAgainAtOnceReusesTheSnapshotAndWritesOneRow() {
        Snapshots snapshots = snapshots();

        Snapshot first = snapshots.take(ALEX, "Alex", SnapshotKind.INVENTORY, () -> "one");
        clock.advance(Duration.ofSeconds(3));
        Snapshot again = snapshots.take(ALEX, "Alex", SnapshotKind.INVENTORY, () -> "two");
        Snapshot ender = snapshots.take(ALEX, "Alex", SnapshotKind.ENDER, () -> "three");

        assertThat(again).isEqualTo(first);
        assertThat(ender).isNotEqualTo(first);
        assertThat(store.saved).hasSize(2);
    }

    @Test
    void aLaterShowingMakesANewSnapshot() {
        Snapshots snapshots = snapshots();

        Snapshot first = snapshots.take(ALEX, "Alex", SnapshotKind.INVENTORY, () -> "one");
        clock.advance(Duration.ofSeconds(11));
        Snapshot later = snapshots.take(ALEX, "Alex", SnapshotKind.INVENTORY, () -> "two");

        assertThat(later.id()).isNotEqualTo(first.id());
        assertThat(later.body()).isEqualTo("two");
    }

    @Test
    void anotherServerFindsTheSnapshotInTheDatabaseUntilItExpires() {
        Snapshot made = snapshots().take(ALEX, "Alex", SnapshotKind.SHULKER, () -> "box");
        Snapshots elsewhere = snapshots();

        assertThat(elsewhere.find(made.id())).contains(made);

        clock.advance(Duration.ofMinutes(31));

        assertThat(elsewhere.find(made.id())).isEmpty();
        elsewhere.purge();
        assertThat(store.rows).isEmpty();
    }
}
