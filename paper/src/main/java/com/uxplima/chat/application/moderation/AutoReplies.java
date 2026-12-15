package com.uxplima.chat.application.moderation;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import java.util.regex.Pattern;

import com.uxplima.chat.application.chat.LineObserver;
import com.uxplima.chat.application.chat.Prepared;
import com.uxplima.chat.application.port.Chatter;
import com.uxplima.chat.application.port.Online;
import com.uxplima.uxmlib.text.message.Messages;

public final class AutoReplies implements LineObserver {

    public record Rule(List<Pattern> triggers, String reply, String permission) {

        public Rule {
            triggers = List.copyOf(triggers);
            Objects.requireNonNull(reply, "reply");
            Objects.requireNonNull(permission, "permission");
        }
    }

    private static final Duration AGAIN = Duration.ofSeconds(60);

    private final Supplier<List<Rule>> rules;
    private final Online online;
    private final Messages messages;
    private final Clock clock;
    private final Map<String, Instant> answered = new ConcurrentHashMap<>();

    public AutoReplies(Supplier<List<Rule>> rules, Online online, Messages messages, Clock clock) {
        this.rules = Objects.requireNonNull(rules, "rules");
        this.online = Objects.requireNonNull(online, "online");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    @Override
    public void delivered(Prepared line, List<Chatter> readers, boolean local) {
        if (!local) {
            return;
        }
        String text = line.body().plain();
        online.byId(line.line().sender()).ifPresent(speaker -> answer(speaker, text));
    }

    private void answer(Chatter speaker, String text) {
        List<Rule> current = rules.get();
        for (int index = 0; index < current.size(); index++) {
            Rule rule = current.get(index);
            if (!rule.permission().isEmpty() && !speaker.hasPermission(rule.permission())) {
                continue;
            }
            if (rule.triggers().stream()
                    .noneMatch(trigger -> trigger.matcher(text).find())) {
                continue;
            }
            Instant now = clock.instant();
            String key = speaker.id() + "/" + index;
            Instant last = answered.get(key);
            if (last != null && last.plus(AGAIN).isAfter(now)) {
                return;
            }
            answered.put(key, now);
            speaker.audience().sendMessage(messages.renderLine(speaker.audience(), rule.reply()));
            return;
        }
    }

    public void forget(java.util.UUID player) {
        answered.keySet().removeIf(key -> key.startsWith(player + "/"));
    }
}
