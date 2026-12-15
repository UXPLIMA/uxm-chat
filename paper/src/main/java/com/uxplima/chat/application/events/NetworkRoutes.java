package com.uxplima.chat.application.events;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Supplier;

import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

import com.uxplima.chat.application.message.StaffKeys;
import com.uxplima.chat.application.port.ApiEvents;
import com.uxplima.chat.application.port.Chatter;
import com.uxplima.chat.application.port.Online;
import com.uxplima.chat.application.port.SettingsStore;
import com.uxplima.chat.application.port.StaffNotifier;
import com.uxplima.chat.application.port.Timers;
import com.uxplima.chat.domain.settings.Toggle;
import com.uxplima.chat.protocol.RouteMessage;
import com.uxplima.uxmlib.text.Text;
import com.uxplima.uxmlib.text.message.Messages;

public final class NetworkRoutes {

    private static final Duration RETRY = Duration.ofMillis(250);
    private static final int TRIES = 20;
    private static final Duration MOVE_WINDOW = Duration.ofSeconds(5);

    @FunctionalInterface
    public interface Resender {

        void resend(Chatter player, Instant from, Instant until, int max);
    }

    private final Online online;
    private final SettingsStore settings;
    private final Messages messages;
    private final Supplier<EventBook> book;
    private final Supplier<String> server;
    private final Consumer<RouteMessage> publish;
    private final Departures departures;
    private final Timers timers;
    private final StaffNotifier staff;
    private final String staffPermission;
    private final String seeVanished;
    private final Resender resender;
    private final ApiEvents api;
    private final Clock clock;

    @SuppressWarnings("TooManyParameters")
    public NetworkRoutes(
            Online online,
            SettingsStore settings,
            Messages messages,
            Supplier<EventBook> book,
            Supplier<String> server,
            Consumer<RouteMessage> publish,
            Departures departures,
            Timers timers,
            StaffNotifier staff,
            String staffPermission,
            String seeVanished,
            Resender resender,
            ApiEvents api,
            Clock clock) {
        this.api = Objects.requireNonNull(api, "api");
        this.online = Objects.requireNonNull(online, "online");
        this.settings = Objects.requireNonNull(settings, "settings");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.book = Objects.requireNonNull(book, "book");
        this.server = Objects.requireNonNull(server, "server");
        this.publish = Objects.requireNonNull(publish, "publish");
        this.departures = Objects.requireNonNull(departures, "departures");
        this.timers = Objects.requireNonNull(timers, "timers");
        this.staff = Objects.requireNonNull(staff, "staff");
        this.staffPermission = Objects.requireNonNull(staffPermission, "staffPermission");
        this.seeVanished = Objects.requireNonNull(seeVanished, "seeVanished");
        this.resender = Objects.requireNonNull(resender, "resender");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public void heard(RouteMessage route) {
        boolean mine = route.deciding().equals(server.get());
        switch (route.kind()) {
            case RouteMessage.SAID -> {
                if (!mine) {
                    show(route);
                }
            }
            case RouteMessage.JOIN, RouteMessage.SWITCH -> {
                if (mine) {
                    landing(route, clock.instant(), 0);
                }
            }
            case RouteMessage.QUIT -> {
                if (mine) {
                    leaving(route, 0);
                }
            }
            default -> {}
        }
    }

    private void landing(RouteMessage route, Instant heardAt, int tries) {
        Optional<Chatter> here = online.byId(route.player());
        if (here.isEmpty()) {
            if (tries < TRIES) {
                timers.later(RETRY, () -> landing(route, heardAt, tries + 1));
            }
            return;
        }
        Chatter player = here.get();
        EventBook now = book.get();
        boolean moved = route.kind().equals(RouteMessage.SWITCH);
        if (moved) {
            resend(player, now.resend(), heardAt);
        }
        if (player.hasPermission(staffPermission)) {
            staff.notify(
                    player.vanished() ? seeVanished : staffPermission,
                    moved ? StaffKeys.STAFF_MOVED : StaffKeys.STAFF_JOINED,
                    Map.of("player", route.name(), "server", route.to(), "from", route.from(), "to", route.to()));
        }
        if (now.network() && !player.vanished()) {
            (moved ? now.networkSwitch() : now.networkJoin())
                    .pick(player.groups(), Optional.empty())
                    .ifPresent(line -> say(route.said(player.displayName(), line)));
        }
    }

    private void leaving(RouteMessage route, int tries) {
        Optional<Departures.Gone> gone = departures.take(route.player());
        if (gone.isEmpty()) {
            if (online.byId(route.player()).isPresent() && tries < TRIES) {
                timers.later(RETRY, () -> leaving(route, tries + 1));
            }
            return;
        }
        EventBook now = book.get();
        if (now.network() && !gone.get().vanished()) {
            now.networkQuit()
                    .pick(gone.get().groups(), Optional.empty())
                    .ifPresent(line -> say(route.said(gone.get().display(), line)));
        }
    }

    private void resend(Chatter player, EventBook.Resend resend, Instant heardAt) {
        Instant until = clock.instant();
        switch (resend.mode()) {
            case OFF -> {}
            case MISSED -> resender.resend(player, heardAt.minus(MOVE_WINDOW), until, resend.lines());
            case RECENT -> resender.resend(player, Instant.EPOCH, until, resend.lines());
        }
    }

    private void say(RouteMessage said) {
        show(said);
        publish.accept(said);
    }

    private void show(RouteMessage said) {
        if (said.line().isBlank()) {
            return;
        }
        TagResolver[] values = {
            Text.placeholder("player", said.name()),
            Text.parsed("display", said.display()),
            Text.placeholder("server", said.deciding()),
            Text.placeholder("from", said.from()),
            Text.placeholder("to", said.to())
        };
        String kind = said.from().isEmpty() ? "NETWORK_JOIN" : said.to().isEmpty() ? "NETWORK_QUIT" : "NETWORK_SWITCH";
        api.serverLine(kind, said.player(), said.name(), messages.renderLine(Audience.empty(), said.line(), values));
        List<Chatter> readers = List.copyOf(online.all());
        for (Chatter reader : readers) {
            if (settings.settingsOf(reader.id()).isOn(Toggle.JOIN_QUIT)) {
                reader.audience().sendMessage(messages.renderLine(reader.audience(), said.line(), values));
            }
        }
    }
}
