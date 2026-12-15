package com.uxplima.chat.domain.channel;

import java.time.Duration;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import org.jspecify.annotations.Nullable;

public record Channel(
        ChannelId id,
        String displayName,
        ChannelKind kind,
        ChannelScope scope,
        String shortcut,
        String marker,
        int radius,
        String sendPermission,
        String readPermission,
        int maxLength,
        Duration slowmode,
        boolean autoJoin,
        String autoJoinPermission,
        String sound,
        boolean allowHere,
        boolean allowEveryone,
        String format,
        Map<String, String> groupFormats,
        boolean staffListen,
        boolean locked) {

    public Channel {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(displayName, "displayName");
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(scope, "scope");
        Objects.requireNonNull(shortcut, "shortcut");
        Objects.requireNonNull(marker, "marker");
        Objects.requireNonNull(sendPermission, "sendPermission");
        Objects.requireNonNull(readPermission, "readPermission");
        Objects.requireNonNull(slowmode, "slowmode");
        Objects.requireNonNull(autoJoinPermission, "autoJoinPermission");
        Objects.requireNonNull(sound, "sound");
        Objects.requireNonNull(format, "format");
        Map<String, String> lowered = new java.util.HashMap<>();
        Objects.requireNonNull(groupFormats, "groupFormats")
                .forEach((group, name) -> lowered.put(group.toLowerCase(java.util.Locale.ROOT), name));
        groupFormats = Map.copyOf(lowered);
        if (kind == ChannelKind.LOCAL && radius < 1) {
            throw new IllegalArgumentException("the local channel " + id + " needs a radius of at least 1");
        }
        if (maxLength < 0) {
            throw new IllegalArgumentException("max-length is not negative in " + id);
        }
        if (slowmode.isNegative()) {
            throw new IllegalArgumentException("slowmode is not negative in " + id);
        }
        if (marker.length() > 3 || (marker.isBlank() && !marker.isEmpty())) {
            throw new IllegalArgumentException("a marker is one to three visible characters in " + id);
        }
    }

    public Optional<String> formatFor(@Nullable String group) {
        if (group != null) {
            String byGroup = groupFormats.get(group.toLowerCase(java.util.Locale.ROOT));
            if (byGroup != null) {
                return Optional.of(byGroup);
            }
        }
        return format.isEmpty() ? Optional.empty() : Optional.of(format);
    }

    public Optional<String> stripMarker(String text) {
        if (marker.isEmpty() || !text.startsWith(marker)) {
            return Optional.empty();
        }
        String rest = text.substring(marker.length());
        if (rest.startsWith(marker) || rest.isBlank()) {
            return Optional.empty();
        }
        return Optional.of(rest.stripLeading());
    }

    public boolean isNetwork() {
        return scope == ChannelScope.NETWORK;
    }

    public Channel withLocked(boolean locked) {
        return new Channel(
                id,
                displayName,
                kind,
                scope,
                shortcut,
                marker,
                radius,
                sendPermission,
                readPermission,
                maxLength,
                slowmode,
                autoJoin,
                autoJoinPermission,
                sound,
                allowHere,
                allowEveryone,
                format,
                groupFormats,
                staffListen,
                locked);
    }

    public Channel withSlowmode(Duration slowmode) {
        return new Channel(
                id,
                displayName,
                kind,
                scope,
                shortcut,
                marker,
                radius,
                sendPermission,
                readPermission,
                maxLength,
                slowmode,
                autoJoin,
                autoJoinPermission,
                sound,
                allowHere,
                allowEveryone,
                format,
                groupFormats,
                staffListen,
                locked);
    }
}
