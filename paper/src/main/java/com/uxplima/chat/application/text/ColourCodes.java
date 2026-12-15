package com.uxplima.chat.application.text;

import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class ColourCodes {

    public record Allowed(boolean colours, boolean hex, boolean decorations, boolean magic) {

        public static Allowed none() {
            return new Allowed(false, false, false, false);
        }

        public static Allowed all() {
            return new Allowed(true, true, true, true);
        }

        boolean any() {
            return colours || hex || decorations || magic;
        }
    }

    private static final Map<Character, String> COLOURS = Map.ofEntries(
            Map.entry('0', "black"),
            Map.entry('1', "dark_blue"),
            Map.entry('2', "dark_green"),
            Map.entry('3', "dark_aqua"),
            Map.entry('4', "dark_red"),
            Map.entry('5', "dark_purple"),
            Map.entry('6', "gold"),
            Map.entry('7', "gray"),
            Map.entry('8', "dark_gray"),
            Map.entry('9', "blue"),
            Map.entry('a', "green"),
            Map.entry('b', "aqua"),
            Map.entry('c', "red"),
            Map.entry('d', "light_purple"),
            Map.entry('e', "yellow"),
            Map.entry('f', "white"));

    private static final Map<Character, String> DECORATIONS =
            Map.of('l', "bold", 'm', "strikethrough", 'n', "underlined", 'o', "italic", 'r', "reset");

    private static final Pattern CODE = Pattern.compile("&(#[0-9a-fA-F]{6}|[0-9a-fk-orA-FK-OR])");
    private static final char SECTION = (char) 0xA7;

    private ColourCodes() {}

    public static String source(String raw, Allowed allowed) {
        String text = raw.replace(String.valueOf(SECTION), "");
        if (!allowed.any()) {
            return Escapes.escape(text);
        }
        StringBuilder out = new StringBuilder(text.length() + 16);
        Matcher matcher = CODE.matcher(text);
        int last = 0;
        while (matcher.find()) {
            String tag = tagFor(matcher.group(1), allowed);
            if (tag == null) {
                continue;
            }
            out.append(Escapes.escape(text.substring(last, matcher.start()))).append(tag);
            last = matcher.end();
        }
        out.append(Escapes.escape(text.substring(last)));
        return out.toString();
    }

    public static String strip(String raw) {
        return CODE.matcher(raw.replace(String.valueOf(SECTION), "")).replaceAll("");
    }

    private static @org.jspecify.annotations.Nullable String tagFor(String code, Allowed allowed) {
        if (code.startsWith("#")) {
            return allowed.hex() ? "<" + code.toLowerCase(Locale.ROOT) + ">" : null;
        }
        char c = Character.toLowerCase(code.charAt(0));
        if (COLOURS.containsKey(c)) {
            return allowed.colours() ? "<" + COLOURS.get(c) + ">" : null;
        }
        if (c == 'k') {
            return allowed.magic() ? "<obfuscated>" : null;
        }
        String decoration = DECORATIONS.get(c);
        if (decoration == null) {
            return null;
        }
        if (c == 'r') {
            return allowed.colours() || allowed.decorations() ? "<reset>" : null;
        }
        return allowed.decorations() ? "<" + decoration + ">" : null;
    }
}
