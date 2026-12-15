package com.uxplima.chat.domain.channel;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

public final class WorldGroups {

    private final Map<String, String> groupOf;

    public WorldGroups(Map<String, List<String>> groups) {
        Objects.requireNonNull(groups, "groups");
        Map<String, String> index = new HashMap<>();
        groups.forEach((group, worlds) -> {
            for (String world : worlds) {
                String previous = index.put(world.toLowerCase(Locale.ROOT), group);
                if (previous != null) {
                    throw new IllegalArgumentException(
                            "the world " + world + " is in both " + previous + " and " + group);
                }
            }
        });
        this.groupOf = Map.copyOf(index);
    }

    public static WorldGroups none() {
        return new WorldGroups(Map.of());
    }

    public String groupOf(String world) {
        String key = world.toLowerCase(Locale.ROOT);
        return groupOf.getOrDefault(key, key);
    }

    public boolean together(String first, String second) {
        return groupOf(first).equals(groupOf(second));
    }
}
