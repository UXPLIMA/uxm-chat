package com.uxplima.chat.domain.colour;

import java.util.Locale;

public enum Modifier {
    BOLD,
    ITALIC,
    UNDERLINED,
    STRIKETHROUGH,
    OBFUSCATED;

    public String tag() {
        return name().toLowerCase(Locale.ROOT);
    }
}
