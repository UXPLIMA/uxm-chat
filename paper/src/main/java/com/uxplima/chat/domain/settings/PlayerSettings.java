package com.uxplima.chat.domain.settings;

import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;

public record PlayerSettings(Set<Toggle> off, MentionStyle mentionStyle, String dndReply) {

    public PlayerSettings {
        Objects.requireNonNull(off, "off");
        off = off.isEmpty() ? Set.of() : Set.copyOf(EnumSet.copyOf(off));
        Objects.requireNonNull(mentionStyle, "mentionStyle");
        Objects.requireNonNull(dndReply, "dndReply");
    }

    public static PlayerSettings defaults() {
        return new PlayerSettings(Set.of(), MentionStyle.SOUND, "");
    }

    public boolean isOn(Toggle toggle) {
        return !off.contains(toggle);
    }

    public PlayerSettings with(Toggle toggle, boolean on) {
        EnumSet<Toggle> next = off.isEmpty() ? EnumSet.noneOf(Toggle.class) : EnumSet.copyOf(off);
        if (on) {
            next.remove(toggle);
        } else {
            next.add(toggle);
        }
        return new PlayerSettings(next, mentionStyle, dndReply);
    }

    public PlayerSettings flip(Toggle toggle) {
        return with(toggle, !isOn(toggle));
    }

    public PlayerSettings withMentionStyle(MentionStyle style) {
        return new PlayerSettings(off, style, dndReply);
    }

    public PlayerSettings withDndReply(String reply) {
        return new PlayerSettings(off, mentionStyle, reply);
    }
}
