package com.uxplima.chat.application.text;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class Polish {

    private static final Pattern STRETCH = Pattern.compile("(\\p{L})\\1{3,}");
    private static final Pattern SPACE_BEFORE_MARK = Pattern.compile("\\s+([,.!?;:])");

    private Polish() {}

    public static String stretch(String text, int limit) {
        if (limit <= 0) {
            return text;
        }
        Matcher matcher = Pattern.compile("(\\p{L})\\1{" + limit + ",}").matcher(text);
        StringBuilder out = new StringBuilder();
        while (matcher.find()) {
            matcher.appendReplacement(
                    out, Matcher.quoteReplacement(matcher.group(1).repeat(limit)));
        }
        matcher.appendTail(out);
        return out.toString();
    }

    public static String grammar(String text) {
        String line = text.strip().replaceAll("\\s{2,}", " ");
        if (line.isEmpty() || !line.contains(" ") || line.startsWith("/") || line.contains("://")) {
            return line;
        }
        line = SPACE_BEFORE_MARK.matcher(line).replaceAll("$1");
        int first = line.codePointAt(0);
        if (Character.isLowerCase(first)) {
            line = new StringBuilder()
                    .appendCodePoint(Character.toUpperCase(first))
                    .append(line.substring(Character.charCount(first)))
                    .toString();
        }
        char last = line.charAt(line.length() - 1);
        if (Character.isLetterOrDigit(last)) {
            line = line + ".";
        }
        return line;
    }

    static boolean stretched(String text) {
        return STRETCH.matcher(text).find();
    }
}
