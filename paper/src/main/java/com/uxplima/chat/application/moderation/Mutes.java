package com.uxplima.chat.application.moderation;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.chat.application.Reply;
import com.uxplima.chat.application.chat.Durations;
import com.uxplima.chat.application.message.ChatKeys;
import com.uxplima.chat.application.port.MuteProvider;
import com.uxplima.uxmlib.text.Text;

public final class Mutes {

    public static final String OWN = "uxmChat";

    private final MuteProvider active;

    public Mutes(List<MuteProvider> found) {
        Objects.requireNonNull(found, "found");
        if (found.isEmpty()) {
            throw new IllegalArgumentException("the own mute is always present");
        }
        this.active = found.getFirst();
    }

    public boolean ownIsActive() {
        return active.name().equals(OWN);
    }

    public String source() {
        return active.name();
    }

    public Optional<MuteProvider.Mute> of(UUID player) {
        return active.muteOf(player);
    }

    public boolean mute(UUID player, Duration length, String reason) {
        return active.mute(player, length, reason);
    }

    public MuteProvider active() {
        return active;
    }

    public Optional<Reply> reply(UUID player, Instant now) {
        return of(player)
                .map(mute -> mute.until().isPresent()
                        ? Reply.of(
                                ChatKeys.MUTED,
                                Text.placeholder(
                                        "until",
                                        " " + Durations.left(now, mute.until().get())),
                                Text.placeholder("reason", mute.reason()))
                        : Reply.of(ChatKeys.MUTED_FOREVER, Text.placeholder("reason", mute.reason())));
    }
}
