package com.uxplima.chat.application.port;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface MuteProvider {

    String name();

    Optional<Mute> muteOf(UUID player);

    boolean mute(UUID player, java.time.Duration length, String reason);

    default boolean unmute(UUID player) {
        return false;
    }

    record Mute(Optional<Instant> until, String reason) {}
}
