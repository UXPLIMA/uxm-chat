package com.uxplima.chat.application.text;

import java.util.Objects;

import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

import org.jspecify.annotations.Nullable;

public record Insert(
        int start, int end, String source, @Nullable TagResolver resolver, String plain) {

    public Insert {
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(plain, "plain");
        if (start < 0 || end < start) {
            throw new IllegalArgumentException("an insert runs forward");
        }
    }
}
