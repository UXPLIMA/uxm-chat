package com.uxplima.chat.application.chat;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.uxplima.chat.application.Permissions;
import com.uxplima.chat.application.port.Chatter;
import com.uxplima.chat.application.port.Roster;
import com.uxplima.chat.application.text.Escapes;
import com.uxplima.chat.application.text.Insert;
import com.uxplima.chat.domain.channel.Channel;

public final class Mentions {

    private static final Pattern AT = Pattern.compile("@([.*]?[A-Za-z0-9_]{1,20})");

    private final Roster roster;
    private final String style;
    private final boolean bareNames;
    private final int maxPerLine;

    public Mentions(Roster roster, String style, boolean bareNames, int maxPerLine) {
        this.roster = Objects.requireNonNull(roster, "roster");
        this.style = Objects.requireNonNull(style, "style");
        this.bareNames = bareNames;
        this.maxPerLine = maxPerLine;
    }

    public record Found(List<Insert> inserts, Set<UUID> players, boolean here, boolean everyone) {}

    public Found find(String raw, Chatter speaker, Channel channel) {
        List<Insert> inserts = new ArrayList<>();
        Set<UUID> players = new LinkedHashSet<>();
        boolean here = false;
        boolean everyone = false;
        Matcher matcher = AT.matcher(raw);
        while (matcher.find() && players.size() < maxPerLine) {
            String word = matcher.group(1);
            String lower = word.toLowerCase(Locale.ROOT);
            if (lower.equals("here") && channel.allowHere() && speaker.hasPermission(Permissions.MENTION_HERE)) {
                here = true;
                inserts.add(insert(matcher.start(), matcher.end(), "here"));
                continue;
            }
            if (lower.equals("everyone")
                    && channel.allowEveryone()
                    && speaker.hasPermission(Permissions.MENTION_EVERYONE)) {
                everyone = true;
                inserts.add(insert(matcher.start(), matcher.end(), "everyone"));
                continue;
            }
            Optional<Roster.Entry> named = roster.byName(word).filter(entry -> !entry.vanished());
            if (named.isPresent() && !named.get().id().equals(speaker.id())) {
                players.add(named.get().id());
                inserts.add(insert(matcher.start(), matcher.end(), named.get().name()));
            }
        }
        if (bareNames) {
            findBare(raw, speaker, inserts, players);
        }
        return new Found(inserts, players, here, everyone);
    }

    private void findBare(String raw, Chatter speaker, List<Insert> inserts, Set<UUID> players) {
        Matcher words = Pattern.compile("\\b[A-Za-z0-9_]{3,16}\\b").matcher(raw);
        while (words.find() && players.size() < maxPerLine) {
            int start = words.start();
            if (start > 0 && raw.charAt(start - 1) == '@') {
                continue;
            }
            Optional<Roster.Entry> named = roster.byName(words.group()).filter(entry -> !entry.vanished());
            if (named.isPresent()
                    && !named.get().id().equals(speaker.id())
                    && players.add(named.get().id())) {
                inserts.add(new Insert(
                        start,
                        words.end(),
                        style.replace("<name>", Escapes.escape(words.group())),
                        null,
                        words.group()));
            }
        }
    }

    private Insert insert(int start, int end, String name) {
        return new Insert(start, end, style.replace("<name>", "@" + Escapes.escape(name)), null, "@" + name);
    }
}
