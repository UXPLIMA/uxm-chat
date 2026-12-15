package com.uxplima.chat.adapter.outbound.config;

import java.util.LinkedHashMap;
import java.util.Map;

import com.uxplima.chat.application.chat.Emojis;
import com.uxplima.uxmlib.config.HoconConfig;

public final class EmojisFile {

    private EmojisFile() {}

    public static Emojis read(HoconConfig config) {
        Map<String, Emojis.Emoji> byShortcut = new LinkedHashMap<>();
        config.nodeAt("emojis").childrenMap().forEach((name, node) -> {
            Emojis.Emoji emoji = new Emojis.Emoji(
                    String.valueOf(name), Nodes.text(node, "glyph", ""), Nodes.text(node, "permission", ""));
            if (emoji.glyph().isEmpty()) {
                return;
            }
            for (String shortcut : Nodes.texts(node, "shortcuts")) {
                if (!shortcut.isBlank()) {
                    byShortcut.put(shortcut, emoji);
                }
            }
        });
        return new Emojis(byShortcut, config.getInt("per-line", 10));
    }
}
