package com.uxplima.chat.domain.channel;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

public final class ChannelCatalog {

    private final Map<ChannelId, Channel> byId;
    private final ChannelId fallback;

    public ChannelCatalog(Collection<Channel> channels, ChannelId fallback) {
        Objects.requireNonNull(channels, "channels");
        Objects.requireNonNull(fallback, "fallback");
        Map<ChannelId, Channel> index = new LinkedHashMap<>();
        Map<String, ChannelId> markers = new LinkedHashMap<>();
        for (Channel channel : channels) {
            if (index.put(channel.id(), channel) != null) {
                throw new IllegalArgumentException("two channels share the id " + channel.id());
            }
            if (!channel.marker().isEmpty()) {
                ChannelId clash = markers.put(channel.marker(), channel.id());
                if (clash != null) {
                    throw new IllegalArgumentException(
                            "the channels " + clash + " and " + channel.id() + " share the marker " + channel.marker());
                }
            }
        }
        if (!index.containsKey(fallback)) {
            throw new IllegalArgumentException("the default channel " + fallback + " is not a channel");
        }
        this.byId = Map.copyOf(index);
        this.fallback = fallback;
    }

    public Optional<Channel> byId(ChannelId id) {
        return Optional.ofNullable(byId.get(id));
    }

    public Optional<Channel> byName(String name) {
        try {
            return byId(new ChannelId(name));
        } catch (IllegalArgumentException notAnId) {
            return Optional.empty();
        }
    }

    public Channel fallback() {
        return java.util.Objects.requireNonNull(byId.get(fallback), "the default channel is checked at build");
    }

    public ChannelId fallbackId() {
        return fallback;
    }

    public Optional<Channel> byShortcut(String command) {
        String wanted = command.toLowerCase(Locale.ROOT);
        return byId.values().stream()
                .filter(channel -> channel.shortcut().equalsIgnoreCase(wanted))
                .findFirst();
    }

    public Optional<Routed> byMarker(String text) {
        List<Channel> marked = new ArrayList<>(byId.values());
        marked.sort(
                Comparator.comparingInt((Channel channel) -> channel.marker().length())
                        .reversed());
        for (Channel channel : marked) {
            Optional<String> rest = channel.stripMarker(text);
            if (rest.isPresent()) {
                return Optional.of(new Routed(channel, rest.get()));
            }
        }
        return Optional.empty();
    }

    public List<Channel> all() {
        List<Channel> sorted = new ArrayList<>(byId.values());
        sorted.sort(Comparator.comparing(channel -> channel.id().value()));
        return List.copyOf(sorted);
    }

    public int size() {
        return byId.size();
    }

    public ChannelCatalog with(Channel channel) {
        Map<ChannelId, Channel> next = new LinkedHashMap<>(byId);
        next.put(channel.id(), channel);
        return new ChannelCatalog(next.values(), fallback);
    }

    public ChannelCatalog without(ChannelId id) {
        if (id.equals(fallback)) {
            throw new IllegalArgumentException("the default channel cannot be removed");
        }
        Map<ChannelId, Channel> next = new LinkedHashMap<>(byId);
        next.remove(id);
        return new ChannelCatalog(next.values(), fallback);
    }

    public record Routed(Channel channel, String text) {}
}
