package com.uxplima.chat.domain.tag;

import java.util.Objects;

public record TagVariant(String id, String display, String permission) {

    public TagVariant {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(display, "display");
        Objects.requireNonNull(permission, "permission");
    }
}
