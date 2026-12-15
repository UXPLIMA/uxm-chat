package com.uxplima.chat.adapter.outbound.config;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

import com.uxplima.chat.application.events.EventBook;
import com.uxplima.chat.application.events.EventLines;
import com.uxplima.uxmlib.config.HoconConfig;
import org.spongepowered.configurate.ConfigurationNode;

public final class EventsFile {

    private EventsFile() {}

    public static EventBook read(HoconConfig config) {
        return new EventBook(
                lines(config.nodeAt("join")),
                lines(config.nodeAt("first-join")),
                lines(config.nodeAt("quit")),
                lines(config.nodeAt("death")),
                lines(config.nodeAt("kick")),
                lines(config.nodeAt("advancement")),
                lines(config.nodeAt("unknown-command")),
                config.getBoolean("unknown-command.rewrite", true),
                lines(config.nodeAt("network", "join")),
                lines(config.nodeAt("network", "switch")),
                lines(config.nodeAt("network", "quit")),
                config.getBoolean("network.enabled", false),
                new EventBook.Resend(
                        resendMode(config.getString("network.resend-after-switch", "missed")),
                        config.getInt("network.resend-lines", 10)));
    }

    private static EventBook.ResendMode resendMode(String written) {
        return switch (written.toLowerCase(Locale.ROOT)) {
            case "off", "none" -> EventBook.ResendMode.OFF;
            case "recent" -> EventBook.ResendMode.RECENT;
            default -> EventBook.ResendMode.MISSED;
        };
    }

    private static EventLines lines(ConfigurationNode node) {
        return new EventLines(Nodes.text(node, "line", ""), map(node.node("groups")), map(node.node("causes")));
    }

    private static Map<String, String> map(ConfigurationNode node) {
        Map<String, String> out = new LinkedHashMap<>();
        node.childrenMap()
                .forEach((key, value) -> out.put(String.valueOf(key).toLowerCase(Locale.ROOT), value.getString("")));
        return out;
    }
}
