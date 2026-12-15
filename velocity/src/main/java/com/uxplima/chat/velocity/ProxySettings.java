package com.uxplima.chat.velocity;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;

import org.spongepowered.configurate.CommentedConfigurationNode;
import org.spongepowered.configurate.hocon.HoconConfigurationLoader;

record ProxySettings(String mode, String host, int port, String redisUri) {

    static final String DIRECT = "direct";
    static final String REDIS = "redis";

    ProxySettings {
        Objects.requireNonNull(mode, "mode");
        Objects.requireNonNull(host, "host");
        Objects.requireNonNull(redisUri, "redisUri");
        if (!mode.equals(DIRECT) && !mode.equals(REDIS)) {
            throw new IllegalArgumentException("network.mode must be direct or redis, got " + mode);
        }
        if (port < 0 || port > 65_535) {
            throw new IllegalArgumentException("network.port must be between 0 and 65535, got " + port);
        }
    }

    static ProxySettings load(Path folder) throws IOException {
        Path file = folder.resolve("config.conf");
        if (Files.notExists(file)) {
            Files.createDirectories(folder);
            try (InputStream defaults =
                    Objects.requireNonNull(ProxySettings.class.getResourceAsStream("/config.conf"), "config.conf")) {
                Files.copy(defaults, file);
            }
        }
        CommentedConfigurationNode root =
                HoconConfigurationLoader.builder().path(file).build().load();
        return new ProxySettings(
                root.node("network", "mode").getString(DIRECT).trim().toLowerCase(java.util.Locale.ROOT),
                root.node("network", "host").getString("127.0.0.1"),
                root.node("network", "port").getInt(25590),
                root.node("network", "redis-uri").getString("redis://127.0.0.1:6379"));
    }
}
