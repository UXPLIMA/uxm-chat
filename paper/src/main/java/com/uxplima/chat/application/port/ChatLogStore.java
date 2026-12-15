package com.uxplima.chat.application.port;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public interface ChatLogStore {

    void append(Entry entry);

    List<Entry> search(Query query);

    int sweep(Instant before);

    record Entry(UUID lineId, UUID sender, String senderName, String channel, String server, String text, Instant at) {

        public Entry {
            Objects.requireNonNull(lineId, "lineId");
            Objects.requireNonNull(sender, "sender");
            Objects.requireNonNull(senderName, "senderName");
            Objects.requireNonNull(channel, "channel");
            Objects.requireNonNull(server, "server");
            Objects.requireNonNull(text, "text");
            Objects.requireNonNull(at, "at");
        }
    }

    record Query(
            Optional<UUID> sender,
            Optional<String> channel,
            Optional<String> words,
            Optional<Instant> since,
            int page,
            int pageSize) {}
}
