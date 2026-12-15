package com.uxplima.chat.adapter.outbound.paper;

import java.time.Clock;
import java.time.Duration;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.bukkit.Server;

import com.uxplima.chat.application.port.MuteProvider;
import com.uxplima.uxmlib.scheduler.Scheduler;
import org.slf4j.Logger;

public final class CachedMutes implements MuteProvider {

    @FunctionalInterface
    public interface Lookup {
        Optional<Mute> read(UUID player) throws ReflectiveOperationException;
    }

    private final String name;
    private final Lookup lookup;
    private final String muteCommand;
    private final Server server;
    private final Scheduler scheduler;
    private final Logger logger;
    private final Clock clock;
    private final Map<UUID, Mute> held = new ConcurrentHashMap<>();
    private volatile boolean warned;

    @SuppressWarnings("TooManyParameters")
    public CachedMutes(
            String name,
            Lookup lookup,
            String muteCommand,
            Server server,
            Scheduler scheduler,
            Logger logger,
            Clock clock) {
        this.name = Objects.requireNonNull(name, "name");
        this.lookup = Objects.requireNonNull(lookup, "lookup");
        this.muteCommand = Objects.requireNonNull(muteCommand, "muteCommand");
        this.server = Objects.requireNonNull(server, "server");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.logger = Objects.requireNonNull(logger, "logger");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    @Override
    public String name() {
        return name;
    }

    @Override
    public Optional<Mute> muteOf(UUID player) {
        Mute mute = held.get(player);
        if (mute == null) {
            return Optional.empty();
        }
        if (mute.until().filter(until -> until.isBefore(clock.instant())).isPresent()) {
            held.remove(player);
            return Optional.empty();
        }
        return Optional.of(mute);
    }

    @Override
    public boolean mute(UUID player, Duration length, String reason) {
        String playerName = server.getOfflinePlayer(player).getName();
        if (playerName == null) {
            return false;
        }
        String command = muteCommand
                .replace("{player}", playerName.replaceAll("[^A-Za-z0-9_.*-]", ""))
                .replace("{seconds}", Long.toString(Math.max(1, length.toSeconds())))
                .replace("{reason}", reason.replaceAll("[\\r\\n]", " "));
        scheduler.global(() -> server.dispatchCommand(server.getConsoleSender(), command));
        held.put(
                player,
                new Mute(
                        length.isZero()
                                ? Optional.empty()
                                : Optional.of(clock.instant().plus(length)),
                        reason));
        scheduler.asyncLater(Duration.ofSeconds(2), () -> refresh(player));
        return true;
    }

    public void refresh(UUID player) {
        try {
            Optional<Mute> mute = lookup.read(player);
            if (mute.isPresent()) {
                held.put(player, mute.get());
            } else {
                held.remove(player);
            }
        } catch (ReflectiveOperationException | RuntimeException | LinkageError broken) {
            if (!warned) {
                warned = true;
                logger.warn("Cannot read mutes from {}; its own chat block still applies: {}", name, broken.toString());
            }
        }
    }

    public void forget(UUID player) {
        held.remove(player);
    }
}
