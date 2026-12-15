package com.uxplima.chat.application.text;

import net.kyori.adventure.text.minimessage.MiniMessage;

public final class Escapes {

    private Escapes() {}

    public static String escape(String text) {
        return MiniMessage.miniMessage().escapeTags(text);
    }

    public static String quoted(String source) {
        return source.replace("\\", "\\\\").replace("'", "\\'");
    }
}
