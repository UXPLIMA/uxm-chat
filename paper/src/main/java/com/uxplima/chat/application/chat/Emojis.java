package com.uxplima.chat.application.chat;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import com.uxplima.chat.application.port.Chatter;
import com.uxplima.chat.application.text.Insert;

public final class Emojis {

    public record Emoji(String name, String glyph, String permission) {

        public Emoji {
            Objects.requireNonNull(name, "name");
            Objects.requireNonNull(glyph, "glyph");
            Objects.requireNonNull(permission, "permission");
        }
    }

    private final Map<String, Emoji> byShortcut;
    private final int perLine;

    public Emojis(Map<String, Emoji> byShortcut, int perLine) {
        this.byShortcut = Map.copyOf(Objects.requireNonNull(byShortcut, "byShortcut"));
        this.perLine = perLine;
    }

    public static Emojis none() {
        return new Emojis(Map.of(), 0);
    }

    public List<Map.Entry<String, Emoji>> usableBy(Chatter chatter) {
        List<Map.Entry<String, Emoji>> usable = new ArrayList<>();
        byShortcut.entrySet().stream()
                .filter(entry -> allowed(chatter, entry.getValue()))
                .sorted(Map.Entry.comparingByKey())
                .forEach(usable::add);
        return usable;
    }

    public List<Insert> find(String raw, Chatter chatter) {
        List<Insert> found = new ArrayList<>();
        if (byShortcut.isEmpty() || perLine <= 0) {
            return found;
        }
        List<String> shortcuts = new ArrayList<>(byShortcut.keySet());
        shortcuts.sort(Comparator.comparingInt(String::length).reversed());
        int at = 0;
        while (at < raw.length() && found.size() < perLine) {
            boolean matched = false;
            for (String shortcut : shortcuts) {
                if (raw.startsWith(shortcut, at)) {
                    Emoji emoji = byShortcut.get(shortcut);
                    if (emoji != null && allowed(chatter, emoji)) {
                        found.add(new Insert(at, at + shortcut.length(), emoji.glyph(), null, shortcut));
                        at += shortcut.length();
                        matched = true;
                        break;
                    }
                }
            }
            if (!matched) {
                at++;
            }
        }
        return found;
    }

    private static boolean allowed(Chatter chatter, Emoji emoji) {
        return emoji.permission().isEmpty() || chatter.hasPermission(emoji.permission());
    }
}
