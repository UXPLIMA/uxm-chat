package com.uxplima.chat.application.custom;

import java.time.Clock;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

import com.uxplima.chat.application.Reply;
import com.uxplima.chat.application.chat.Durations;
import com.uxplima.chat.application.message.ChatKeys;
import com.uxplima.chat.application.port.Chatter;
import com.uxplima.chat.application.port.Conditions;
import com.uxplima.chat.domain.command.CustomCommand;
import com.uxplima.uxmlib.text.Text;

public final class CustomCommands {

    public sealed interface Outcome permits Usage, Wait, Ran {}

    public record Usage(String line) implements Outcome {}

    public record Wait(Reply reply) implements Outcome {}

    public record Ran() implements Outcome {}

    private static final Pattern UNSAFE = Pattern.compile("[^\\p{L}\\p{N}_.-]");

    private final Conditions conditions;
    private final Clock clock;
    private final Map<String, Instant> lastRun = new ConcurrentHashMap<>();

    public CustomCommands(Conditions conditions, Clock clock) {
        this.conditions = Objects.requireNonNull(conditions, "conditions");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public Outcome run(Chatter player, CustomCommand command, List<String> words) {
        if (!command.fits(words.size())) {
            return new Usage(command.usage());
        }
        Instant now = clock.instant();
        String key = player.id() + "/" + command.name();
        Instant[] before = new Instant[1];
        boolean[] claimed = new boolean[1];
        lastRun.compute(key, (ignored, last) -> {
            if (!command.cooldown().isZero()
                    && last != null
                    && last.plus(command.cooldown()).isAfter(now)) {
                return last;
            }
            before[0] = last;
            claimed[0] = true;
            return now;
        });
        if (!claimed[0]) {
            Instant last = lastRun.getOrDefault(key, now);
            return new Wait(Reply.of(
                    ChatKeys.SLOWMODE, Text.placeholder("time", Durations.left(now, last.plus(command.cooldown())))));
        }
        Map<String, String> values = values(player, words);
        if (!command.conditions().isEmpty() && !conditions.meet(player, command.conditions(), values)) {
            lastRun.computeIfPresent(key, (ignored, last) -> last.equals(now) ? before[0] : last);
            conditions.act(player, command.denied(), values);
            return new Ran();
        }
        conditions.act(player, command.actions(), values);
        return new Ran();
    }

    public void forget(UUID player) {
        lastRun.keySet().removeIf(key -> key.startsWith(player + "/"));
    }

    private static Map<String, String> values(Chatter player, List<String> typed) {
        List<String> words = typed.stream()
                .map(word -> UNSAFE.matcher(word).replaceAll(""))
                .filter(word -> !word.isEmpty())
                .toList();
        Map<String, String> values = new HashMap<>();
        values.put("args", String.join(" ", words));
        values.put("player", player.name());
        for (int index = 0; index < words.size(); index++) {
            values.put("arg" + (index + 1), words.get(index));
            values.put("args" + (index + 1), String.join(" ", words.subList(index, words.size())));
        }
        return values;
    }

    public static Optional<String> usageOf(CustomCommand command) {
        return command.usage().isBlank() ? Optional.empty() : Optional.of(command.usage());
    }
}
