package com.uxplima.chat.domain.format;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.chat.domain.channel.Channel;

public final class FormatBook {

    private final Map<String, Format> byName;
    private final String fallback;
    private final List<String> groupOrder;
    private final Map<String, String> groupFormats;

    public FormatBook(
            Map<String, Format> byName, String fallback, List<String> groupOrder, Map<String, String> groupFormats) {
        this.byName = Map.copyOf(Objects.requireNonNull(byName, "byName"));
        this.fallback = Objects.requireNonNull(fallback, "fallback");
        this.groupOrder = List.copyOf(Objects.requireNonNull(groupOrder, "groupOrder"));
        this.groupFormats = Map.copyOf(Objects.requireNonNull(groupFormats, "groupFormats"));
        if (!byName.containsKey(fallback)) {
            throw new IllegalArgumentException("the default format " + fallback + " is not a format");
        }
        groupFormats.forEach((group, format) -> {
            if (!byName.containsKey(format)) {
                throw new IllegalArgumentException("the group " + group + " names the unknown format " + format);
            }
        });
    }

    public Optional<String> rankedGroup(List<String> groups) {
        for (String ranked : groupOrder) {
            for (String group : groups) {
                if (ranked.equalsIgnoreCase(group)) {
                    return Optional.of(ranked);
                }
            }
        }
        return groups.isEmpty() ? Optional.empty() : Optional.of(groups.getFirst());
    }

    public Format pick(Channel channel, List<String> groups) {
        Optional<String> group = rankedGroup(groups);
        Optional<Format> fromChannel = channel.formatFor(group.orElse(null)).flatMap(this::byName);
        if (fromChannel.isPresent()) {
            return fromChannel.get();
        }
        Optional<Format> fromGroup = group.map(groupFormats::get).flatMap(this::byName);
        return fromGroup.orElseGet(() -> Objects.requireNonNull(byName.get(fallback), "checked at build"));
    }

    public Optional<Format> byName(String name) {
        return Optional.ofNullable(byName.get(name));
    }

    public boolean has(String name) {
        return byName.containsKey(name);
    }
}
