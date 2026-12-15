package com.uxplima.chat.discord;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import com.uxplima.uxmlib.config.HoconConfig;
import org.spongepowered.configurate.ConfigurationNode;

record DiscordSettings(
        String token,
        String guild,
        boolean postNetworkLines,
        List<Bridge> bridges,
        Target events,
        Set<String> eventKinds,
        Target moderation,
        String avatar,
        int maxLength,
        Map<String, String> texts) {

    DiscordSettings {
        Objects.requireNonNull(token, "token");
        Objects.requireNonNull(guild, "guild");
        bridges = List.copyOf(bridges);
        Objects.requireNonNull(events, "events");
        eventKinds = Set.copyOf(eventKinds);
        Objects.requireNonNull(moderation, "moderation");
        Objects.requireNonNull(avatar, "avatar");
        texts = Map.copyOf(texts);
    }

    record Target(String discordChannel, String webhook) {

        Target {
            Objects.requireNonNull(discordChannel, "discordChannel");
            Objects.requireNonNull(webhook, "webhook");
        }

        boolean isSet() {
            return !discordChannel.isBlank() || !webhook.isBlank();
        }
    }

    record Bridge(String channel, Target target, boolean toGame, boolean toDiscord) {

        Bridge {
            Objects.requireNonNull(channel, "channel");
            Objects.requireNonNull(target, "target");
        }
    }

    Optional<Bridge> bridgeOf(String channel) {
        return bridges.stream()
                .filter(bridge -> bridge.channel().equalsIgnoreCase(channel))
                .findFirst();
    }

    Optional<Bridge> bridgeForDiscord(String discordChannel) {
        return bridges.stream()
                .filter(bridge -> bridge.target().discordChannel().equals(discordChannel))
                .findFirst();
    }

    String text(String key, Map<String, String> values) {
        String out = texts.getOrDefault(key, key);
        for (Map.Entry<String, String> value : values.entrySet()) {
            out = out.replace("{" + value.getKey() + "}", value.getValue());
        }
        return out;
    }

    static DiscordSettings read(HoconConfig config) {
        List<Bridge> bridges = new ArrayList<>();
        for (ConfigurationNode node : config.nodeAt("bridges").childrenList()) {
            bridges.add(new Bridge(
                    node.node("channel").getString(""),
                    target(node),
                    node.node("to-game").getBoolean(true),
                    node.node("to-discord").getBoolean(true)));
        }
        Map<String, String> texts = new java.util.LinkedHashMap<>();
        config.nodeAt("texts")
                .childrenMap()
                .forEach((key, value) -> texts.put(String.valueOf(key), value.getString("")));
        return new DiscordSettings(
                secret(config.getString("bot.token", "")),
                config.getString("bot.guild", ""),
                config.getBoolean("post-network-lines", true),
                bridges,
                target(config.nodeAt("events")),
                config.getList("events.kinds", String.class).stream()
                        .map(kind -> kind.toUpperCase(Locale.ROOT).replace('-', '_'))
                        .collect(Collectors.toSet()),
                target(config.nodeAt("moderation-log")),
                config.getString("avatar", "https://mc-heads.net/avatar/{uuid}/64"),
                Math.max(1, config.getInt("max-length", 256)),
                texts);
    }

    private static Target target(ConfigurationNode node) {
        return new Target(
                node.node("discord-channel").getString(""),
                secret(node.node("webhook").getString("")));
    }

    private static String secret(String written) {
        if (written.startsWith("env:")) {
            return Objects.requireNonNullElse(System.getenv(written.substring(4)), "");
        }
        return written;
    }
}
