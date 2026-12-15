package com.uxplima.chat.adapter.outbound.config;

import java.time.Duration;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

import com.uxplima.chat.application.moderation.AutoReplies;
import com.uxplima.chat.application.moderation.Ladder;
import com.uxplima.chat.domain.filter.Detector;
import com.uxplima.chat.domain.filter.FilterAction;
import com.uxplima.chat.domain.filter.FilterEngine;
import com.uxplima.chat.domain.filter.Rule;
import com.uxplima.chat.domain.filter.detect.Advert;
import com.uxplima.chat.domain.filter.detect.Caps;
import com.uxplima.chat.domain.filter.detect.Duplicate;
import com.uxplima.chat.domain.filter.detect.Flood;
import com.uxplima.chat.domain.filter.detect.Parrot;
import com.uxplima.chat.domain.filter.detect.Phone;
import com.uxplima.chat.domain.filter.detect.Repeat;
import com.uxplima.chat.domain.filter.detect.SpamRate;
import com.uxplima.chat.domain.filter.detect.Swear;
import com.uxplima.chat.domain.filter.detect.Unicode;
import com.uxplima.chat.domain.filter.detect.Whitespace;
import com.uxplima.uxmlib.config.HoconConfig;
import org.spongepowered.configurate.ConfigurationNode;

public final class FiltersFile {

    public record Read(
            FilterEngine engine,
            List<Ladder.Rung> rungs,
            int decayPerDay,
            List<AutoReplies.Rule> autoReplies,
            Set<String> commands,
            List<String> problems) {}

    private FiltersFile() {}

    public static Read read(
            HoconConfig config, java.util.function.Function<String, List<String>> words, List<String> lists) {
        List<String> problems = new ArrayList<>();
        Set<String> allowedWords = lower(Nodes.texts(config.nodeAt("allowlist"), "words"));
        Set<String> allowedHosts = lower(Nodes.texts(config.nodeAt("allowlist"), "domains"));
        List<Detector> detectors = new ArrayList<>();
        ConfigurationNode filters = config.nodeAt("filters");
        filters.childrenMap().forEach((key, node) -> {
            String name = String.valueOf(key);
            if (!Nodes.flag(node, "enabled", true)) {
                return;
            }
            try {
                Rule rule = rule(node);
                switch (name) {
                    case "spam" ->
                        detectors.add(new SpamRate(
                                rule,
                                Nodes.number(node, "lines", 5),
                                Duration.ofSeconds(Nodes.number(node, "window-seconds", 4))));
                    case "duplicate" ->
                        detectors.add(new Duplicate(
                                rule,
                                Nodes.number(node, "lookback", 3),
                                Nodes.decimal(node, "similarity", 0.85),
                                lower(Nodes.texts(node, "allowed"))));
                    case "caps" ->
                        detectors.add(new Caps(
                                rule, Nodes.number(node, "min-letters", 6), Nodes.decimal(node, "max-ratio", 0.7)));
                    case "advert" -> detectors.add(new Advert(rule, allowedHosts));
                    case "phone" -> detectors.add(new Phone(rule));
                    case "parrot" ->
                        detectors.add(new Parrot(
                                rule, Nodes.number(node, "min-length", 12), Nodes.decimal(node, "similarity", 0.9)));
                    case "flood" -> detectors.add(new Flood(rule, Nodes.number(node, "max-run", 4)));
                    case "whitespace" -> detectors.add(new Whitespace(rule, Nodes.number(node, "max-run", 3)));
                    case "repeat" ->
                        detectors.add(new Repeat(
                                rule, Nodes.number(node, "max-repeats", 4), lower(Nodes.texts(node, "allowed"))));
                    case "swear" -> detectors.add(swear(node, rule, allowedWords, words, lists, problems));
                    case "unicode" -> detectors.add(unicode(node, rule));
                    default -> problems.add("filters.conf names an unknown filter: " + name);
                }
            } catch (IllegalArgumentException wrong) {
                problems.add("filters.conf: the filter " + name + " is off: " + wrong.getMessage());
            }
        });
        List<Ladder.Rung> rungs = new ArrayList<>();
        for (ConfigurationNode rung : config.nodeAt("ladder", "rungs").childrenList()) {
            rungs.add(new Ladder.Rung(Nodes.number(rung, "points", 10), Nodes.texts(rung, "actions")));
        }
        List<AutoReplies.Rule> replies = new ArrayList<>();
        config.nodeAt("auto-replies").childrenMap().forEach((key, node) -> {
            List<Pattern> triggers = new ArrayList<>();
            for (String trigger : Nodes.texts(node, "triggers")) {
                try {
                    triggers.add(Pattern.compile(trigger, Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE));
                } catch (PatternSyntaxException wrong) {
                    problems.add("filters.conf: the auto reply " + key + " has a broken trigger: " + trigger);
                }
            }
            if (!triggers.isEmpty()) {
                replies.add(new AutoReplies.Rule(
                        triggers, Nodes.text(node, "reply", ""), Nodes.text(node, "permission", "")));
            }
        });
        return new Read(
                new FilterEngine(detectors),
                rungs,
                config.getInt("ladder.decay-per-day", 5),
                replies,
                lower(Nodes.texts(config.nodeAt(), "commands")),
                problems);
    }

    private static Rule rule(ConfigurationNode node) {
        return new Rule(
                FilterAction.valueOf(Nodes.text(node, "action", "block").toUpperCase(Locale.ROOT)),
                Nodes.number(node, "points", 1),
                new HashSet<>(Nodes.texts(node, "channels")),
                Nodes.text(node, "censor-with", "*"));
    }

    private static Swear swear(
            ConfigurationNode node,
            Rule rule,
            Set<String> allowed,
            java.util.function.Function<String, List<String>> words,
            List<String> lists,
            List<String> problems) {
        Set<String> list = new HashSet<>(Nodes.texts(node, "words"));
        Set<String> files = new java.util.LinkedHashSet<>(lists);
        files.addAll(Nodes.texts(node, "word-files"));
        for (String file : files) {
            list.addAll(words.apply(file));
        }
        List<Pattern> patterns = new ArrayList<>();
        for (String pattern : Nodes.texts(node, "patterns")) {
            try {
                patterns.add(Pattern.compile(pattern, Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE));
            } catch (PatternSyntaxException wrong) {
                problems.add("filters.conf: a swear pattern is broken and skipped: " + pattern);
            }
        }
        return new Swear(
                rule,
                list,
                patterns,
                allowed,
                Nodes.flag(node, "fuzzy", true),
                Nodes.flag(node, "reversed", true),
                Nodes.number(node, "split-lines", 3));
    }

    private static Unicode unicode(ConfigurationNode node, Rule rule) {
        Set<Unicode.Category> categories = EnumSet.noneOf(Unicode.Category.class);
        for (String category : Nodes.texts(node, "categories")) {
            categories.add(
                    Unicode.Category.valueOf(category.toUpperCase(Locale.ROOT).replace('-', '_')));
        }
        return new Unicode(rule, categories, Nodes.decimal(node, "max-foreign-ratio", 1));
    }

    private static Set<String> lower(List<String> words) {
        Set<String> lowered = new HashSet<>();
        words.forEach(word -> lowered.add(word.toLowerCase(Locale.ROOT)));
        return lowered;
    }
}
