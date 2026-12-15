package com.uxplima.chat.domain.announce;

import java.time.Duration;
import java.time.LocalTime;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public record Bundle(
        String id,
        Duration interval,
        boolean random,
        Optional<LocalTime> from,
        Optional<LocalTime> until,
        List<Announcement> announcements) {

    public Bundle {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(interval, "interval");
        Objects.requireNonNull(from, "from");
        Objects.requireNonNull(until, "until");
        announcements = List.copyOf(announcements);
        if (interval.toSeconds() < 5) {
            throw new IllegalArgumentException("bundle " + id + " runs more often than every 5 seconds");
        }
    }

    public boolean open(LocalTime now) {
        if (from.isEmpty() || until.isEmpty()) {
            return true;
        }
        LocalTime start = from.get();
        LocalTime end = until.get();
        if (!end.isBefore(start)) {
            return !now.isBefore(start) && now.isBefore(end);
        }
        return !now.isBefore(start) || now.isBefore(end);
    }
}
