package com.uxplima.chat.adapter.outbound.storage;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.uxplima.chat.application.port.IgnoreStore;
import com.uxplima.chat.domain.social.IgnoreList;
import com.uxplima.chat.domain.social.IgnoreMode;

public final class SqlIgnores implements IgnoreStore, PlayerCache {

    private final Writes writes;
    private final String table;
    private final Map<UUID, IgnoreList> loaded = new ConcurrentHashMap<>();

    SqlIgnores(Writes writes, String table) {
        this.writes = Objects.requireNonNull(writes, "writes");
        this.table = Objects.requireNonNull(table, "table");
    }

    @Override
    public void load(UUID player) {
        Map<UUID, IgnoreMode> ignored = new HashMap<>();
        writes.database()
                .transaction(sql -> sql.query(
                        "SELECT target_id, mode FROM " + table + " WHERE owner_id = ?",
                        statement -> statement.setString(1, player.toString()),
                        row -> Map.entry(row.getString("target_id"), row.getString("mode"))))
                .forEach(row -> {
                    try {
                        ignored.put(UUID.fromString(row.getKey()), IgnoreMode.valueOf(row.getValue()));
                    } catch (IllegalArgumentException unreadable) {
                        writes.logger().warn("Skipping an unreadable ignore of {}", player);
                    }
                });
        loaded.put(player, new IgnoreList(player, ignored));
    }

    @Override
    public void unload(UUID player) {
        loaded.remove(player);
    }

    @Override
    public IgnoreList of(UUID owner) {
        IgnoreList held = loaded.get(owner);
        return held != null ? held : IgnoreList.empty(owner);
    }

    @Override
    public void save(IgnoreList list) {
        if (loaded.containsKey(list.owner())) {
            loaded.put(list.owner(), list);
        }
        List<Map.Entry<UUID, IgnoreMode>> rows = List.copyOf(list.ignored().entrySet());
        writes.later("the ignores of " + list.owner(), sql -> {
            sql.update(
                    "DELETE FROM " + table + " WHERE owner_id = ?",
                    statement -> statement.setString(1, list.owner().toString()));
            for (Map.Entry<UUID, IgnoreMode> row : rows) {
                sql.update("INSERT INTO " + table + " (owner_id, target_id, mode) VALUES (?, ?, ?)", statement -> {
                    statement.setString(1, list.owner().toString());
                    statement.setString(2, row.getKey().toString());
                    statement.setString(3, row.getValue().name());
                });
            }
        });
    }
}
