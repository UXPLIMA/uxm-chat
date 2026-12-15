package com.uxplima.chat.application.events;

import java.util.Objects;

public record EventBook(
        EventLines join,
        EventLines firstJoin,
        EventLines quit,
        EventLines death,
        EventLines kick,
        EventLines advancement,
        EventLines unknownCommand,
        boolean rewriteUnknown,
        EventLines networkJoin,
        EventLines networkSwitch,
        EventLines networkQuit,
        boolean network,
        Resend resend) {

    public enum ResendMode {
        OFF,
        MISSED,
        RECENT
    }

    public record Resend(ResendMode mode, int lines) {

        public Resend {
            Objects.requireNonNull(mode, "mode");
            lines = Math.max(0, lines);
        }
    }

    public EventBook {
        Objects.requireNonNull(join, "join");
        Objects.requireNonNull(firstJoin, "firstJoin");
        Objects.requireNonNull(quit, "quit");
        Objects.requireNonNull(death, "death");
        Objects.requireNonNull(kick, "kick");
        Objects.requireNonNull(advancement, "advancement");
        Objects.requireNonNull(unknownCommand, "unknownCommand");
        Objects.requireNonNull(networkJoin, "networkJoin");
        Objects.requireNonNull(networkSwitch, "networkSwitch");
        Objects.requireNonNull(networkQuit, "networkQuit");
        Objects.requireNonNull(resend, "resend");
    }

    public static EventBook silent() {
        EventLines none = EventLines.silent();
        return new EventBook(
                none,
                none,
                none,
                none,
                none,
                none,
                none,
                false,
                none,
                none,
                none,
                false,
                new Resend(ResendMode.OFF, 0));
    }
}
