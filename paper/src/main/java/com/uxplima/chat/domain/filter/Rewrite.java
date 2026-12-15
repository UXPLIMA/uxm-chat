package com.uxplima.chat.domain.filter;

import java.util.Locale;

public enum Rewrite {
    NONE,
    LOWER_CASE,
    SQUEEZE_SPACES;

    public String apply(String text) {
        return switch (this) {
            case NONE -> text;
            case LOWER_CASE -> text.toLowerCase(Locale.ROOT);
            case SQUEEZE_SPACES -> text.replaceAll("\\s{2,}", " ");
        };
    }
}
