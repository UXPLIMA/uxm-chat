package com.uxplima.chat.application.chat;

import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class Durations {

    private static final Pattern PART = Pattern.compile("(\\d{1,9})([smhdw])");

    private Durations() {}

    public static Optional<Duration> parse(String text) {
        String written = text.strip().toLowerCase(Locale.ROOT);
        if (written.isEmpty()) {
            return Optional.empty();
        }
        Matcher matcher = PART.matcher(written);
        Duration total = Duration.ZERO;
        int at = 0;
        while (matcher.find()) {
            if (matcher.start() != at) {
                return Optional.empty();
            }
            long amount = Long.parseLong(matcher.group(1));
            total = total.plus(
                    switch (matcher.group(2)) {
                        case "s" -> Duration.ofSeconds(amount);
                        case "m" -> Duration.ofMinutes(amount);
                        case "h" -> Duration.ofHours(amount);
                        case "d" -> Duration.ofDays(amount);
                        default -> Duration.ofDays(amount * 7);
                    });
            at = matcher.end();
        }
        return at == written.length() && !total.isZero() ? Optional.of(total) : Optional.empty();
    }

    public static String left(Instant now, Instant until) {
        return of(Duration.between(now, until));
    }

    public static String of(Duration duration) {
        long seconds = Math.max(1, (duration.toMillis() + 999) / 1000);
        long days = seconds / 86_400;
        long hours = seconds % 86_400 / 3600;
        long minutes = seconds % 3600 / 60;
        long rest = seconds % 60;
        StringBuilder out = new StringBuilder();
        if (days > 0) {
            out.append(days).append("d ");
        }
        if (hours > 0) {
            out.append(hours).append("h ");
        }
        if (minutes > 0 && days == 0) {
            out.append(minutes).append("m ");
        }
        if (rest > 0 && days == 0 && hours == 0) {
            out.append(rest).append('s');
        }
        return out.toString().strip();
    }
}
