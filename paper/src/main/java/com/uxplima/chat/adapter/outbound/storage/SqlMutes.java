package com.uxplima.chat.adapter.outbound.storage;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

import com.uxplima.chat.application.port.MuteProvider;

public final class SqlMutes implements MuteProvider, PlayerCache {

    private record Held(Instant until, String reason) {}

    public record Change(UUID player, boolean muted, long until, String reason) {}

    private final Writes writes;
    private final String table;
    private final Clock clock;
    private final Map<UUID, Held> loaded = new ConcurrentHashMap<>();
    private volatile Consumer<Change> changed = change -> {};

    SqlMutes(Writes writes, String table, Clock clock) {
        this.writes = Objects.requireNonNull(writes, "writes");
        this.table = Objects.requireNonNull(table, "table");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    @Override
    public String name() {
        return com.uxplima.chat.application.moderation.Mutes.OWN;
    }

    @Override
    public void load(UUID player) {
        writes.database()
                .transaction(sql -> sql.queryFirst(
                        "SELECT until_at, reason FROM " + table + " WHERE player_id = ?",
                        statement -> statement.setString(1, player.toString()),
                        row -> new Held(Instant.ofEpochMilli(row.getLong("until_at")), row.getString("reason"))))
                .ifPresentOrElse(held -> loaded.put(player, held), () -> loaded.remove(player));
    }

    public void onChange(Consumer<Change> told) {
        this.changed = Objects.requireNonNull(told, "told");
    }

    public void heard(Change change) {
        if (change.muted()) {
            loaded.put(change.player(), new Held(Instant.ofEpochMilli(change.until()), change.reason()));
        } else {
            loaded.remove(change.player());
        }
    }

    @Override
    public void unload(UUID player) {
        loaded.remove(player);
    }

    @Override
    public Optional<Mute> muteOf(UUID player) {
        Held held = loaded.get(player);
        if (held == null) {
            return Optional.empty();
        }
        boolean forever = held.until().toEpochMilli() == 0;
        if (!forever && held.until().isBefore(clock.instant())) {
            loaded.remove(player);
            return Optional.empty();
        }
        return Optional.of(new Mute(forever ? Optional.empty() : Optional.of(held.until()), held.reason()));
    }

    @Override
    public boolean mute(UUID player, Duration length, String reason) {
        return mute(player, length, reason, "console");
    }

    public boolean mute(UUID player, Duration length, String reason, String by) {
        Instant until = length.isZero() ? Instant.EPOCH : clock.instant().plus(length);
        loaded.put(player, new Held(until, reason));
        changed.accept(new Change(player, true, until.toEpochMilli(), reason));
        String upsert = writes.database()
                .dialect()
                .upsert(table, "player_id", List.of("player_id", "until_at", "reason", "muted_by"));
        writes.later(
                "the mute of " + player,
                sql -> sql.update(upsert, statement -> {
                    statement.setString(1, player.toString());
                    statement.setLong(2, until.toEpochMilli());
                    statement.setString(3, reason);
                    statement.setString(4, by);
                }));
        return true;
    }

    @Override
    public boolean unmute(UUID player) {
        loaded.remove(player);
        changed.accept(new Change(player, false, 0, ""));
        writes.later(
                "the mute of " + player,
                sql -> sql.update(
                        "DELETE FROM " + table + " WHERE player_id = ?",
                        statement -> statement.setString(1, player.toString())));
        return true;
    }
}
