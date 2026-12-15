package com.uxplima.chat.domain.tag;

import java.util.Locale;
import java.util.Objects;
import java.util.regex.Pattern;

public record TagId(String value) {

    private static final Pattern SHAPE = Pattern.compile("[a-z0-9_-]{1,32}");

    public TagId {
        Objects.requireNonNull(value, "value");
        if (!SHAPE.matcher(value).matches()) {
            throw new IllegalArgumentException("a tag id is 1 to 32 of a-z, 0-9, _ and -: " + value);
        }
    }

    public static TagId of(String written) {
        return new TagId(written.strip().toLowerCase(Locale.ROOT));
    }

    public static boolean valid(String written) {
        return SHAPE.matcher(written.strip().toLowerCase(Locale.ROOT)).matches();
    }

    @Override
    public String toString() {
        return value;
    }
}
