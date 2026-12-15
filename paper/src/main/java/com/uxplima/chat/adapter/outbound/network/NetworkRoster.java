package com.uxplima.chat.adapter.outbound.network;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.uxplima.chat.application.port.Chatter;
import com.uxplima.chat.application.port.Online;
import com.uxplima.chat.application.port.Roster;
import com.uxplima.chat.protocol.PresenceMessage;

public final class NetworkRoster implements Roster {

    static final Duration STALE = Duration.ofSeconds(90);

    private final Online online;
    private final String server;
    private final Clock clock;
    private final String staffPermission;
    private final Map<String, Announced> remote = new ConcurrentHashMap<>();

    private record Announced(List<Entry> players, Instant at) {}

    public NetworkRoster(Online online, String server, Clock clock, String staffPermission) {
        this.online = Objects.requireNonNull(online, "online");
        this.server = Objects.requireNonNull(server, "server");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.staffPermission = Objects.requireNonNull(staffPermission, "staffPermission");
    }

    public void heard(PresenceMessage message) {
        if (message.server().equals(server)) {
            return;
        }
        List<Entry> players = message.players().stream()
                .map(entry -> new Entry(entry.id(), entry.name(), message.server(), entry.vanished(), entry.staff()))
                .toList();
        remote.put(message.server(), new Announced(players, clock.instant()));
    }

    public PresenceMessage mine() {
        List<PresenceMessage.Entry> players = new ArrayList<>();
        for (Chatter chatter : online.all()) {
            players.add(new PresenceMessage.Entry(
                    chatter.id(), chatter.name(), chatter.vanished(), chatter.hasPermission(staffPermission)));
        }
        return new PresenceMessage(server, players);
    }

    @Override
    public Optional<Entry> byName(String name) {
        String wanted = name.toLowerCase(Locale.ROOT);
        return all().stream()
                .filter(entry -> entry.name().toLowerCase(Locale.ROOT).equals(wanted))
                .findFirst();
    }

    @Override
    public Optional<Entry> byId(UUID id) {
        return all().stream().filter(entry -> entry.id().equals(id)).findFirst();
    }

    @Override
    public Collection<Entry> all() {
        List<Entry> all = new ArrayList<>();
        for (Chatter chatter : online.all()) {
            all.add(new Entry(
                    chatter.id(), chatter.name(), server, chatter.vanished(), chatter.hasPermission(staffPermission)));
        }
        Instant cutoff = clock.instant().minus(STALE);
        remote.entrySet().removeIf(entry -> entry.getValue().at().isBefore(cutoff));
        remote.values()
                .forEach(announced -> announced.players().stream()
                        .filter(entry ->
                                all.stream().noneMatch(local -> local.id().equals(entry.id())))
                        .forEach(all::add));
        return all;
    }

    @Override
    public boolean listedElsewhere(UUID id) {
        Instant cutoff = clock.instant().minus(STALE);
        return remote.values().stream()
                .filter(announced -> !announced.at().isBefore(cutoff))
                .anyMatch(announced -> announced.players().stream()
                        .anyMatch(entry -> entry.id().equals(id)));
    }

    public List<String> servers() {
        List<String> servers = new ArrayList<>(remote.keySet());
        servers.add(server);
        servers.sort(String::compareTo);
        return servers;
    }

    public String server() {
        return server;
    }
}
