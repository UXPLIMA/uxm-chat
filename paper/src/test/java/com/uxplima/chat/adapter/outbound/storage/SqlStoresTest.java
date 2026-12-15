package com.uxplima.chat.adapter.outbound.storage;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.reflect.Proxy;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;

import com.uxplima.chat.application.port.GameScoreStore;
import com.uxplima.chat.domain.snapshot.Snapshot;
import com.uxplima.chat.domain.snapshot.SnapshotKind;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.storage.migration.MigrationResources;
import com.uxplima.uxmlib.storage.sql.Database;
import com.uxplima.uxmlib.storage.testing.EveryBackend;
import com.uxplima.uxmlib.storage.testing.RealDatabase;
import org.slf4j.LoggerFactory;

class SqlStoresTest {

    private static final UUID ALEX = UUID.fromString("00000000-0000-0000-0000-00000000000a");
    private static final Instant NOW = Instant.parse("2026-10-29T12:00:00Z");

    private static final Scheduler NO_SCHEDULER = (Scheduler) Proxy.newProxyInstance(
            Scheduler.class.getClassLoader(), new Class<?>[] {Scheduler.class}, (proxy, method, args) -> {
                throw new UnsupportedOperationException(method.getName());
            });

    private static final Scheduler AT_ONCE = (Scheduler) Proxy.newProxyInstance(
            Scheduler.class.getClassLoader(), new Class<?>[] {Scheduler.class}, (proxy, method, args) -> {
                if (method.getName().equals("async") && args.length == 1 && args[0] instanceof Runnable work) {
                    work.run();
                    return null;
                }
                throw new UnsupportedOperationException(method.getName());
            });

    private static Database migrated(RealDatabase real) {
        Database database = real.open();
        real.settings()
                .migrate(
                        database,
                        MigrationResources.loadRequired(SqlStoresTest.class.getClassLoader(), "db/migration"),
                        "players");
        return database;
    }

    private static Writes writes(Database database) {
        return new Writes(database, NO_SCHEDULER, LoggerFactory.getLogger("test"));
    }

    @EveryBackend
    void aSnapshotOpensUntilItExpiresAndThePurgeRemovesIt(RealDatabase real) {
        try (Database database = migrated(real)) {
            SqlSnapshots store =
                    new SqlSnapshots(writes(database), real.settings().table("snapshots"));
            Snapshot kept =
                    new Snapshot(UUID.randomUUID(), ALEX, "Alex", SnapshotKind.ENDER, "AAEC", NOW.plusSeconds(60));
            Snapshot old =
                    new Snapshot(UUID.randomUUID(), ALEX, "Alex", SnapshotKind.INVENTORY, "AAEC", NOW.minusSeconds(60));
            store.save(kept);
            store.save(old);

            assertThat(store.find(kept.id())).contains(kept);

            store.purge(NOW);

            assertThat(store.find(kept.id())).contains(kept);
            assertThat(store.find(old.id())).isEmpty();
        }
    }

    @EveryBackend
    void aWinCountsAndAStreakRunsOnlyWhileItContinues(RealDatabase real) {
        try (Database database = migrated(real)) {
            SqlGameScores scores =
                    new SqlGameScores(writes(database), real.settings().table("game_scores"));

            scores.win(ALEX, "Alex", false);
            scores.win(ALEX, "Alex", true);
            GameScoreStore.Score third = scores.win(ALEX, "Alex", true);
            GameScoreStore.Score broken = scores.win(ALEX, "Alex", false);

            assertThat(third.streak()).isEqualTo(3);
            assertThat(broken.wins()).isEqualTo(4);
            assertThat(broken.streak()).isEqualTo(1);
            assertThat(broken.bestStreak()).isEqualTo(3);
            assertThat(scores.top(5))
                    .singleElement()
                    .satisfies(top -> assertThat(top.wins()).isEqualTo(4));
        }
    }

    @EveryBackend
    void aMuteSetOnOneServerHoldsOnAnotherAndLiftsThereToo(RealDatabase real) {
        try (Database database = migrated(real)) {
            Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
            Writes writes = new Writes(database, AT_ONCE, LoggerFactory.getLogger("test"));
            SqlMutes lobby = new SqlMutes(writes, real.settings().table("mutes"), clock);
            SqlMutes survival = new SqlMutes(writes, real.settings().table("mutes"), clock);
            survival.load(ALEX);
            lobby.onChange(survival::heard);

            lobby.mute(ALEX, Duration.ofMinutes(2), "spam", "Sam");

            assertThat(survival.muteOf(ALEX))
                    .hasValueSatisfying(mute -> assertThat(mute.until()).contains(NOW.plusSeconds(120)));

            lobby.unmute(ALEX);

            assertThat(survival.muteOf(ALEX)).isEmpty();
            survival.heard(new SqlMutes.Change(ALEX, true, 0, "stale"));
            survival.load(ALEX);
            assertThat(survival.muteOf(ALEX))
                    .as("a join reads the row, which is gone")
                    .isEmpty();
        }
    }
}
