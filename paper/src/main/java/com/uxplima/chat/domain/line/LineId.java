package com.uxplima.chat.domain.line;

import java.util.Objects;
import java.util.UUID;

public record LineId(UUID value) {

    public LineId {
        Objects.requireNonNull(value, "value");
    }

    public static LineId random() {
        return new LineId(UUID.randomUUID());
    }

    @Override
    public String toString() {
        return value.toString();
    }
}
