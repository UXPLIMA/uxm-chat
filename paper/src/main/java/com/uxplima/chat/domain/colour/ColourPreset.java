package com.uxplima.chat.domain.colour;

import java.util.List;
import java.util.Objects;
import java.util.regex.Pattern;

public record ColourPreset(
        String id,
        String display,
        String icon,
        int order,
        String permission,
        ColourPattern pattern,
        List<String> colours) {

    private static final Pattern HEX = Pattern.compile("#[0-9a-fA-F]{6}");
    private static final Pattern NAME = Pattern.compile("[a-z_]{3,16}");

    public ColourPreset {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(display, "display");
        Objects.requireNonNull(icon, "icon");
        Objects.requireNonNull(permission, "permission");
        Objects.requireNonNull(pattern, "pattern");
        colours = List.copyOf(colours);
        for (String colour : colours) {
            if (!HEX.matcher(colour).matches() && !NAME.matcher(colour).matches()) {
                throw new IllegalArgumentException(
                        "preset " + id + " has a colour that is neither #rrggbb nor a name: " + colour);
            }
        }
        int needed =
                switch (pattern) {
                    case SOLID -> 1;
                    case RAINBOW -> 0;
                    default -> 2;
                };
        if (colours.size() < needed) {
            throw new IllegalArgumentException("preset " + id + " needs at least " + needed + " colours");
        }
    }

    public static boolean isHex(String text) {
        return HEX.matcher(text).matches();
    }
}
