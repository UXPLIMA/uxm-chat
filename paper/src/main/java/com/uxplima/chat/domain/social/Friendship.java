package com.uxplima.chat.domain.social;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record Friendship(UUID owner, UUID friend, Instant since, boolean favourite) {

    public Friendship {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(friend, "friend");
        Objects.requireNonNull(since, "since");
        if (owner.equals(friend)) {
            throw new IllegalArgumentException("a player is not their own friend");
        }
    }
}
