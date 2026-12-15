package com.uxplima.chat.domain.social;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record Mail(
        UUID id, UUID from, String fromName, UUID to, String body, Instant sentAt, boolean read, boolean queued) {

    public Mail {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(from, "from");
        Objects.requireNonNull(fromName, "fromName");
        Objects.requireNonNull(to, "to");
        Objects.requireNonNull(body, "body");
        Objects.requireNonNull(sentAt, "sentAt");
    }
}
