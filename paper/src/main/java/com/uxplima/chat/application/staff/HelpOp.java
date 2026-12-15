package com.uxplima.chat.application.staff;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

import com.uxplima.chat.application.Permissions;
import com.uxplima.chat.application.Reply;
import com.uxplima.chat.application.chat.Durations;
import com.uxplima.chat.application.message.StaffKeys;
import com.uxplima.chat.application.port.Chatter;
import com.uxplima.chat.application.port.StaffNotifier;
import com.uxplima.uxmlib.text.Text;

public final class HelpOp {

    public static final String STAFF = Permissions.STAFF_HELPOP;

    private final StaffNotifier staff;
    private final Supplier<Duration> cooldown;
    private final Clock clock;
    private final String server;
    private final Map<UUID, Instant> asked = new ConcurrentHashMap<>();

    public HelpOp(StaffNotifier staff, Supplier<Duration> cooldown, Clock clock, String server) {
        this.staff = Objects.requireNonNull(staff, "staff");
        this.cooldown = Objects.requireNonNull(cooldown, "cooldown");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.server = Objects.requireNonNull(server, "server");
    }

    public Reply ask(Chatter player, String text) {
        Instant now = clock.instant();
        Instant last = asked.get(player.id());
        if (last != null && last.plus(cooldown.get()).isAfter(now) && !player.hasPermission(STAFF)) {
            return Reply.of(
                    StaffKeys.HELPOP_COOLDOWN,
                    Text.placeholder("time", Durations.left(now, last.plus(cooldown.get()))));
        }
        asked.put(player.id(), now);
        staff.notify(STAFF, StaffKeys.STAFF_HELPOP, Map.of("player", player.name(), "server", server, "text", text));
        return Reply.of(StaffKeys.HELPOP_SENT);
    }

    public void forget(UUID player) {
        asked.remove(player);
    }
}
