package com.uxplima.chat.domain.format;

import java.util.List;
import java.util.Objects;

public record Format(String name, List<FormatPart> parts) {

    public Format {
        Objects.requireNonNull(name, "name");
        parts = List.copyOf(Objects.requireNonNull(parts, "parts"));
        if (parts.isEmpty()) {
            throw new IllegalArgumentException("the format " + name + " has no parts");
        }
        if (parts.stream().noneMatch(part -> part.template().contains("<message>"))) {
            throw new IllegalArgumentException("the format " + name + " never shows <message>");
        }
    }
}
