package com.uxplima.chat.domain.format;

import java.util.Objects;

public record FormatPart(String name, String template, String hover, String click) {

    public FormatPart {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(template, "template");
        Objects.requireNonNull(hover, "hover");
        Objects.requireNonNull(click, "click");
        if (!click.isEmpty() && !click.matches("^(suggest|run|url|copy):.*")) {
            throw new IllegalArgumentException(
                    "the part " + name + " has a click that is not suggest, run, url or copy");
        }
    }

    public static FormatPart plain(String name, String template) {
        return new FormatPart(name, template, "", "");
    }
}
