package com.uxplima.chat.domain.colour;

import java.util.EnumSet;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

public record ColourChoice(Optional<String> preset, Optional<String> hex, Set<Modifier> modifiers) {

    public ColourChoice {
        Objects.requireNonNull(preset, "preset");
        Objects.requireNonNull(hex, "hex");
        modifiers = modifiers.isEmpty() ? Set.of() : Set.copyOf(EnumSet.copyOf(modifiers));
        if (preset.isPresent() && hex.isPresent()) {
            throw new IllegalArgumentException("a choice is a preset or a hex colour, not both");
        }
    }

    public static ColourChoice none() {
        return new ColourChoice(Optional.empty(), Optional.empty(), Set.of());
    }

    public boolean empty() {
        return preset.isEmpty() && hex.isEmpty() && modifiers.isEmpty();
    }

    public ColourChoice withPreset(String id) {
        return new ColourChoice(Optional.of(id), Optional.empty(), modifiers);
    }

    public ColourChoice withHex(String colour) {
        return new ColourChoice(Optional.empty(), Optional.of(colour), modifiers);
    }

    public ColourChoice withoutColour() {
        return new ColourChoice(Optional.empty(), Optional.empty(), modifiers);
    }

    public ColourChoice flip(Modifier modifier) {
        EnumSet<Modifier> next = modifiers.isEmpty() ? EnumSet.noneOf(Modifier.class) : EnumSet.copyOf(modifiers);
        if (!next.remove(modifier)) {
            next.add(modifier);
        }
        return new ColourChoice(preset, hex, next);
    }
}
