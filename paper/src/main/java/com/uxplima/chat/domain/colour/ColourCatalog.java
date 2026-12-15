package com.uxplima.chat.domain.colour;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public record ColourCatalog(
        Map<String, ColourPreset> presets, Map<String, String> named, Map<String, String> groupDefaults) {

    public ColourCatalog {
        presets = Map.copyOf(presets);
        named = Map.copyOf(named);
        groupDefaults = Map.copyOf(groupDefaults);
    }

    public static ColourCatalog empty() {
        return new ColourCatalog(Map.of(), Map.of(), Map.of());
    }

    public Optional<ColourPreset> byId(String id) {
        return Optional.ofNullable(presets.get(id));
    }

    public List<ColourPreset> sorted() {
        return presets.values().stream()
                .sorted(Comparator.comparingInt(ColourPreset::order).thenComparing(ColourPreset::id))
                .toList();
    }

    public Optional<ColourPreset> defaultFor(List<String> groups) {
        for (String group : groups) {
            String id = groupDefaults.get(group);
            if (id != null && presets.containsKey(id)) {
                return Optional.of(presets.get(id));
            }
        }
        return Optional.empty();
    }
}
