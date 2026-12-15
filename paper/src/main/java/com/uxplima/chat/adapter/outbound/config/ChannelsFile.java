package com.uxplima.chat.adapter.outbound.config;

import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import com.uxplima.chat.domain.channel.Channel;
import com.uxplima.chat.domain.channel.ChannelId;
import com.uxplima.chat.domain.channel.ChannelKind;
import com.uxplima.chat.domain.channel.ChannelScope;
import com.uxplima.uxmlib.config.HoconConfig;
import org.spongepowered.configurate.ConfigurationNode;

public final class ChannelsFile {

    private ChannelsFile() {}

    public static List<Channel> read(HoconConfig config) {
        List<Channel> channels = new ArrayList<>();
        config.nodeAt("channels").childrenMap().forEach((id, node) -> channels.add(channel(String.valueOf(id), node)));
        return channels;
    }

    static Channel channel(String id, ConfigurationNode node) {
        Map<String, String> groupFormats = new LinkedHashMap<>();
        node.node("group-formats")
                .childrenMap()
                .forEach((group, format) -> groupFormats.put(String.valueOf(group), format.getString("")));
        return new Channel(
                new ChannelId(id),
                Nodes.text(node, "display-name", id),
                ChannelKind.valueOf(Nodes.text(node, "kind", "global").toUpperCase(Locale.ROOT)),
                ChannelScope.valueOf(Nodes.text(node, "scope", "server").toUpperCase(Locale.ROOT)),
                Nodes.text(node, "shortcut", ""),
                Nodes.text(node, "marker", ""),
                Nodes.number(node, "radius", 100),
                Nodes.text(node, "send-permission", ""),
                Nodes.text(node, "read-permission", ""),
                Nodes.number(node, "max-length", 0),
                Duration.ofSeconds(Nodes.number(node, "slowmode-seconds", 0)),
                Nodes.flag(node, "auto-join", true),
                Nodes.text(node, "auto-join-permission", ""),
                Nodes.text(node, "sound", ""),
                Nodes.flag(node, "allow-here", false),
                Nodes.flag(node, "allow-everyone", false),
                Nodes.text(node, "format", ""),
                groupFormats,
                Nodes.flag(node, "staff-listen", false),
                false);
    }
}
