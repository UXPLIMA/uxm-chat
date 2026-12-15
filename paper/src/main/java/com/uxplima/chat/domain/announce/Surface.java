package com.uxplima.chat.domain.announce;

import java.util.Locale;
import java.util.Optional;

public enum Surface {
    CHAT,
    ACTION_BAR,
    TITLE,
    BOSS_BAR,
    SOUND;

    public static Optional<Surface> read(String written) {
        String name = written.strip().toUpperCase(Locale.ROOT).replace('-', '_').replace(' ', '_');
        for (Surface surface : values()) {
            if (surface.name().equals(name)) {
                return Optional.of(surface);
            }
        }
        return Optional.empty();
    }

    public String word() {
        return name().toLowerCase(Locale.ROOT).replace('_', '-');
    }
}
