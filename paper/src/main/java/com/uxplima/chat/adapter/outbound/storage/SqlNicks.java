package com.uxplima.chat.adapter.outbound.storage;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.uxplima.chat.application.port.NickStore;

public final class SqlNicks implements NickStore, PlayerCache {

    private final Writes writes;
    private final String table;
    private final Map<UUID, String> loaded = new ConcurrentHashMap<>();

    SqlNicks(Writes writes, String table) {
        this.writes = Objects.requireNonNull(writes, "writes");
        this.table = Objects.requireNonNull(table, "table");
    }

    @Override
    public void load(UUID player) {
        writes.database()
                .transaction(sql -> sql.queryFirst(
                        "SELECT nick FROM " + table + " WHERE player_id = ?",
                        statement -> statement.setString(1, player.toString()),
                        row -> row.getString("nick")))
                .ifPresent(nick -> loaded.put(player, nick));
    }

    @Override
    public void unload(UUID player) {
        loaded.remove(player);
    }

    @Override
    public Optional<String> of(UUID player) {
        return Optional.ofNullable(loaded.get(player));
    }

    @Override
    public Optional<UUID> holderOf(String key) {
        return writes.database()
                .transaction(sql -> sql.queryFirst(
                        "SELECT player_id FROM " + table + " WHERE nick_key = ?",
                        statement -> statement.setString(1, key),
                        row -> UUID.fromString(row.getString("player_id"))));
    }

    @Override
    public void save(UUID player, String source, String key) {
        loaded.put(player, source);
        String upsert =
                writes.database().dialect().upsert(table, "player_id", List.of("player_id", "nick", "nick_key"));
        writes.later(
                "the nick of " + player,
                sql -> sql.update(upsert, statement -> {
                    statement.setString(1, player.toString());
                    statement.setString(2, source);
                    statement.setString(3, key);
                }));
    }

    @Override
    public void clear(UUID player) {
        loaded.remove(player);
        writes.later(
                "the nick of " + player,
                sql -> sql.update(
                        "DELETE FROM " + table + " WHERE player_id = ?",
                        statement -> statement.setString(1, player.toString())));
    }
}
