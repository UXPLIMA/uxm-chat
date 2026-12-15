package com.uxplima.chat.domain.filter;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

public record FilterContext(
        String text,
        List<String> ownRecent,
        List<Instant> ownTimes,
        List<String> othersRecent,
        String channel,
        Instant now) {

    public FilterContext {
        Objects.requireNonNull(text, "text");
        ownRecent = List.copyOf(Objects.requireNonNull(ownRecent, "ownRecent"));
        ownTimes = List.copyOf(Objects.requireNonNull(ownTimes, "ownTimes"));
        othersRecent = List.copyOf(Objects.requireNonNull(othersRecent, "othersRecent"));
        Objects.requireNonNull(channel, "channel");
        Objects.requireNonNull(now, "now");
    }
}
