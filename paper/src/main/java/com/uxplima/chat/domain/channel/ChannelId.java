package com.uxplima.chat.domain.channel;

import java.util.Locale;
import java.util.regex.Pattern;

public record ChannelId(String value) {

    private static final Pattern ALLOWED = Pattern.compile("^[a-z0-9_-]{1,32}$");

    public ChannelId {
        if (value == null) {
            throw new IllegalArgumentException("a channel id is not null");
        }
        value = value.toLowerCase(Locale.ROOT);
        if (!ALLOWED.matcher(value).matches()) {
            throw new IllegalArgumentException("a channel id must match " + ALLOWED.pattern() + ", got: " + value);
        }
    }

    @Override
    public String toString() {
        return value;
    }
}
