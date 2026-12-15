package com.uxplima.chat.adapter.outbound.config;

import java.util.List;
import java.util.Objects;

import org.spongepowered.configurate.ConfigurationNode;
import org.spongepowered.configurate.serialize.SerializationException;

final class Nodes {

    private Nodes() {}

    static String text(ConfigurationNode node, String key, String fallback) {
        return Objects.requireNonNullElse(node.node(key).getString(fallback), fallback);
    }

    static int number(ConfigurationNode node, String key, int fallback) {
        return node.node(key).getInt(fallback);
    }

    static double decimal(ConfigurationNode node, String key, double fallback) {
        return node.node(key).getDouble(fallback);
    }

    static boolean flag(ConfigurationNode node, String key, boolean fallback) {
        return node.node(key).getBoolean(fallback);
    }

    static List<String> texts(ConfigurationNode node, String key) {
        try {
            List<String> read = node.node(key).getList(String.class, List.of());
            return read == null ? List.of() : List.copyOf(read);
        } catch (SerializationException unreadable) {
            return List.of();
        }
    }
}
