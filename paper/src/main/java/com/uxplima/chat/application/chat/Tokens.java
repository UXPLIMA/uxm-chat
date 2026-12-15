package com.uxplima.chat.application.chat;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.uxplima.chat.application.port.Chatter;
import com.uxplima.chat.application.port.TokenSource;
import com.uxplima.chat.application.text.Escapes;
import com.uxplima.chat.application.text.Insert;

public final class Tokens {

    private static final Pattern TOKEN = Pattern.compile("\\[(\\[)?([A-Za-z/][A-Za-z0-9_/-]{0,31})](])?");

    private final TokenSource source;
    private final int perLine;

    public Tokens(TokenSource source, int perLine) {
        this.source = source;
        this.perLine = perLine;
    }

    public List<Insert> find(String raw, Chatter chatter) {
        List<Insert> found = new ArrayList<>();
        Matcher matcher = TOKEN.matcher(raw);
        int drawn = 0;
        while (matcher.find()) {
            String name = matcher.group(2).toLowerCase(Locale.ROOT);
            if (matcher.group(1) != null && matcher.group(3) != null) {
                String literal = "[" + matcher.group(2) + "]";
                found.add(new Insert(matcher.start(), matcher.end(), Escapes.escape(literal), null, literal));
                continue;
            }
            if (drawn >= perLine) {
                continue;
            }
            int index = drawn;
            source.render(name, chatter, matcher.start(), matcher.end(), index).ifPresent(insert -> found.add(insert));
            drawn++;
        }
        return found;
    }
}
