package com.uxplima.chat.application.events;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.uxplima.chat.application.port.Chatter;

public final class Departures {

    private static final Duration KEPT = Duration.ofSeconds(15);

    private final Clock clock;
    private final Map<UUID, Gone> gone = new ConcurrentHashMap<>();

    public Departures(Clock clock) {
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public record Gone(String name, String display, List<String> groups, boolean vanished, Instant at) {

        public Gone {
            Objects.requireNonNull(name, "name");
            Objects.requireNonNull(display, "display");
            groups = List.copyOf(groups);
            Objects.requireNonNull(at, "at");
        }
    }

    public void left(Chatter chatter) {
        Instant now = clock.instant();
        gone.values().removeIf(entry -> entry.at().plus(KEPT).isBefore(now));
        gone.put(
                chatter.id(),
                new Gone(chatter.name(), chatter.displayName(), chatter.groups(), chatter.vanished(), now));
    }

    public Optional<Gone> take(UUID player) {
        Gone entry = gone.remove(player);
        if (entry == null || entry.at().plus(KEPT).isBefore(clock.instant())) {
            return Optional.empty();
        }
        return Optional.of(entry);
    }
}
