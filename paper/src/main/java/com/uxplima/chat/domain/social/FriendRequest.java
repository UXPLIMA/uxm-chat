package com.uxplima.chat.domain.social;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record FriendRequest(UUID from, UUID to, Instant sentAt) {

    public FriendRequest {
        Objects.requireNonNull(from, "from");
        Objects.requireNonNull(to, "to");
        Objects.requireNonNull(sentAt, "sentAt");
    }

    public boolean expired(Instant now, Duration lifetime) {
        return sentAt.plus(lifetime).isBefore(now);
    }
}
