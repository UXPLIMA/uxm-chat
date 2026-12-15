package com.uxplima.chat.application.moderation;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import java.util.function.Supplier;

import com.uxplima.chat.application.Permissions;
import com.uxplima.chat.application.chat.ChatService;
import com.uxplima.chat.application.chat.LineObserver;
import com.uxplima.chat.application.chat.Prepared;
import com.uxplima.chat.application.message.ModerationKeys;
import com.uxplima.chat.application.port.AiJudge;
import com.uxplima.chat.application.port.Chatter;
import com.uxplima.chat.application.port.StaffNotifier;

public final class AiReview implements LineObserver {

    public static final String BYPASS = Permissions.BYPASS_AI;

    public record Settings(int perMinute, int points, int minLength) {}

    private final Supplier<Settings> settings;
    private final AiJudge judge;
    private final Ladder ladder;
    private final StaffNotifier staff;
    private final Consumer<Runnable> async;
    private final Clock clock;
    private final AtomicReference<List<Instant>> asked = new AtomicReference<>(List.of());

    @SuppressWarnings("TooManyParameters")
    public AiReview(
            Supplier<Settings> settings,
            AiJudge judge,
            Ladder ladder,
            StaffNotifier staff,
            Consumer<Runnable> async,
            Clock clock) {
        this.settings = Objects.requireNonNull(settings, "settings");
        this.judge = Objects.requireNonNull(judge, "judge");
        this.ladder = Objects.requireNonNull(ladder, "ladder");
        this.staff = Objects.requireNonNull(staff, "staff");
        this.async = Objects.requireNonNull(async, "async");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    @Override
    public void delivered(Prepared line, List<Chatter> readers, boolean local) {
        if (!local) {
            return;
        }
        String text = line.body().plain();
        Settings current = settings.get();
        if (text.length() < current.minLength() || !allowed(current.perMinute())) {
            return;
        }
        boolean bypass = readers.stream()
                .filter(reader -> reader.id().equals(line.line().sender()))
                .anyMatch(speaker -> speaker.hasPermission(BYPASS));
        if (bypass) {
            return;
        }
        async.accept(() -> judge.judge(text).ifPresent(reason -> {
            ladder.add(line.line().sender(), current.points());
            staff.notify(
                    ChatService.STAFF_FILTER,
                    ModerationKeys.STAFF_AI,
                    Map.of(
                            "player",
                            line.line().senderName(),
                            "channel",
                            line.channel().id().value(),
                            "reason",
                            reason,
                            "text",
                            text));
        }));
    }

    private boolean allowed(int perMinute) {
        Instant now = clock.instant();
        Instant minuteAgo = now.minus(Duration.ofMinutes(1));
        while (true) {
            List<Instant> before = Objects.requireNonNull(asked.get(), "asked");
            List<Instant> recent =
                    before.stream().filter(at -> !at.isBefore(minuteAgo)).toList();
            if (recent.size() >= perMinute) {
                return false;
            }
            List<Instant> after = new ArrayList<>(recent);
            after.add(now);
            if (asked.compareAndSet(before, List.copyOf(after))) {
                return true;
            }
        }
    }
}
