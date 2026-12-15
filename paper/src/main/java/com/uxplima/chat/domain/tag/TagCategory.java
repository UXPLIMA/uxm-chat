package com.uxplima.chat.domain.tag;

import java.util.Objects;

public record TagCategory(TagId id, String display, String icon, int order, String permission) {

    public TagCategory {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(display, "display");
        Objects.requireNonNull(icon, "icon");
        Objects.requireNonNull(permission, "permission");
    }
}
