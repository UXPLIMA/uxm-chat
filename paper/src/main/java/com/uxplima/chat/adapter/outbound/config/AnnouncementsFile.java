package com.uxplima.chat.adapter.outbound.config;

import java.time.Duration;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import com.uxplima.chat.domain.announce.Announcement;
import com.uxplima.chat.domain.announce.Bundle;
import com.uxplima.chat.domain.announce.Surface;
import com.uxplima.uxmlib.config.HoconConfig;
import org.spongepowered.configurate.ConfigurationNode;

public final class AnnouncementsFile {

    public record Read(List<Bundle> bundles, List<String> problems) {}

    private AnnouncementsFile() {}

    public static Read read(HoconConfig config) {
        List<Bundle> bundles = new ArrayList<>();
        List<String> problems = new ArrayList<>();
        for (Map.Entry<Object, ? extends ConfigurationNode> entry :
                config.nodeAt("bundles").childrenMap().entrySet()) {
            String id = String.valueOf(entry.getKey());
            ConfigurationNode node = entry.getValue();
            try {
                List<Announcement> announcements = new ArrayList<>();
                for (Map.Entry<Object, ? extends ConfigurationNode> one :
                        node.node("announcements").childrenMap().entrySet()) {
                    announcements.add(announcement(String.valueOf(one.getKey()), one.getValue()));
                }
                bundles.add(new Bundle(
                        id,
                        Duration.ofSeconds(Nodes.number(node, "interval-seconds", 300)),
                        Nodes.text(node, "order", "sequential").equalsIgnoreCase("random"),
                        time(Nodes.text(node, "from", "")),
                        time(Nodes.text(node, "until", "")),
                        announcements));
            } catch (IllegalArgumentException | DateTimeParseException broken) {
                problems.add("announcements.conf: the bundle " + id + " is skipped: " + broken.getMessage());
            }
        }
        return new Read(bundles, problems);
    }

    private static Announcement announcement(String id, ConfigurationNode node) {
        Set<Surface> surfaces = EnumSet.noneOf(Surface.class);
        for (String name : Nodes.texts(node, "surfaces")) {
            Surface.read(name).ifPresent(surfaces::add);
        }
        return new Announcement(
                id,
                Nodes.texts(node, "lines"),
                surfaces.isEmpty() ? EnumSet.of(Surface.CHAT) : surfaces,
                Nodes.text(node, "sound", ""),
                Nodes.text(node, "permission", ""),
                Nodes.texts(node, "worlds"),
                Nodes.number(node, "min-online", 0),
                Duration.ofMinutes(Nodes.number(node, "min-playtime-minutes", 0)),
                Nodes.flag(node, "once-per-session", false),
                Nodes.flag(node, "centred", false),
                Nodes.flag(node, "enabled", true),
                Nodes.text(node, "condition", ""));
    }

    private static Optional<LocalTime> time(String written) {
        return written.isBlank() ? Optional.empty() : Optional.of(LocalTime.parse(written.strip()));
    }
}
