package com.uxplima.chat.application.moderation;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.function.BiConsumer;

import com.uxplima.chat.application.port.InfractionStore;

public final class Ladder {

    public record Rung(int points, List<String> actions) {

        public Rung {
            actions = List.copyOf(Objects.requireNonNull(actions, "actions"));
        }
    }

    private final InfractionStore store;
    private final Clock clock;
    private final List<Rung> rungs;
    private final int decayPerDay;
    private final BiConsumer<UUID, Rung> fire;

    public Ladder(InfractionStore store, Clock clock, List<Rung> rungs, int decayPerDay, BiConsumer<UUID, Rung> fire) {
        this.store = Objects.requireNonNull(store, "store");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.rungs = rungs.stream()
                .sorted(java.util.Comparator.comparingInt(Rung::points))
                .toList();
        this.decayPerDay = decayPerDay;
        this.fire = Objects.requireNonNull(fire, "fire");
    }

    public int add(UUID player, int points) {
        if (points <= 0) {
            return current(player);
        }
        Instant now = clock.instant();
        InfractionStore.Score before = decayed(store.scoreOf(player), now);
        int after = before.points() + points;
        store.saveScore(player, new InfractionStore.Score(after, before.decayedAt()));
        for (Rung rung : rungs) {
            if (before.points() < rung.points() && after >= rung.points()) {
                fire.accept(player, rung);
            }
        }
        return after;
    }

    public int current(UUID player) {
        return decayed(store.scoreOf(player), clock.instant()).points();
    }

    private InfractionStore.Score decayed(InfractionStore.Score score, Instant now) {
        if (decayPerDay <= 0 || score.points() == 0) {
            return new InfractionStore.Score(score.points(), now);
        }
        long days = Duration.between(score.decayedAt(), now).toDays();
        if (days <= 0) {
            return score;
        }
        int left = (int) Math.max(0, score.points() - days * decayPerDay);
        return new InfractionStore.Score(left, score.decayedAt().plus(Duration.ofDays(days)));
    }
}
