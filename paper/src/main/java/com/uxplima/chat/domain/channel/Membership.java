package com.uxplima.chat.domain.channel;

import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;

public record Membership(ChannelId active, Set<ChannelId> listening) {

    public Membership {
        Objects.requireNonNull(active, "active");
        Set<ChannelId> heard = new LinkedHashSet<>(Objects.requireNonNull(listening, "listening"));
        heard.add(active);
        listening = Set.copyOf(heard);
    }

    public boolean hears(ChannelId channel) {
        return listening.contains(channel);
    }

    public Membership switchTo(ChannelId channel) {
        return new Membership(channel, listening);
    }

    public Membership listen(ChannelId channel) {
        Set<ChannelId> next = new LinkedHashSet<>(listening);
        next.add(channel);
        return new Membership(active, next);
    }

    public Membership leave(ChannelId channel, ChannelId fallback) {
        Set<ChannelId> next = new LinkedHashSet<>(listening);
        next.remove(channel);
        return new Membership(active.equals(channel) ? fallback : active, next);
    }
}
