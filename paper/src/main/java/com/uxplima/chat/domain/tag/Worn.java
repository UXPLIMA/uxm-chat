package com.uxplima.chat.domain.tag;

import java.util.Objects;
import java.util.Optional;

public record Worn(TagId tag, Optional<String> variant) {

    public Worn {
        Objects.requireNonNull(tag, "tag");
        Objects.requireNonNull(variant, "variant");
    }
}
