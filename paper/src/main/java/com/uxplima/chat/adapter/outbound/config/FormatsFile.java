package com.uxplima.chat.adapter.outbound.config;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.uxplima.chat.domain.format.Format;
import com.uxplima.chat.domain.format.FormatBook;
import com.uxplima.chat.domain.format.FormatPart;
import com.uxplima.uxmlib.config.HoconConfig;
import org.spongepowered.configurate.ConfigurationNode;

public final class FormatsFile {

    private FormatsFile() {}

    public static FormatBook read(HoconConfig config) {
        Map<String, Format> formats = new LinkedHashMap<>();
        config.nodeAt("formats").childrenMap().forEach((name, node) -> {
            List<FormatPart> parts = new ArrayList<>();
            for (ConfigurationNode part : node.node("parts").childrenList()) {
                parts.add(new FormatPart(
                        Nodes.text(part, "name", "part"),
                        Nodes.text(part, "template", ""),
                        Nodes.text(part, "hover", ""),
                        Nodes.text(part, "click", "")));
            }
            formats.put(String.valueOf(name), new Format(String.valueOf(name), parts));
        });
        if (formats.isEmpty()) {
            formats.put(
                    "default",
                    new Format(
                            "default",
                            List.of(
                                    FormatPart.plain("prefix", "<prefix>"),
                                    new FormatPart("name", "<display>", "", "suggest:/msg <sender> "),
                                    FormatPart.plain("message", "<gray>: </gray><message>"))));
        }
        Map<String, String> groupFormats = new LinkedHashMap<>();
        config.nodeAt("group-formats")
                .childrenMap()
                .forEach((group, node) ->
                        groupFormats.put(String.valueOf(group).toLowerCase(java.util.Locale.ROOT), node.getString("")));
        List<String> order = Nodes.texts(config.nodeAt(), "group-order");
        String fallback = config.getString("default", "default");
        return new FormatBook(
                formats,
                formats.containsKey(fallback)
                        ? fallback
                        : formats.keySet().iterator().next(),
                order,
                groupFormats);
    }
}
