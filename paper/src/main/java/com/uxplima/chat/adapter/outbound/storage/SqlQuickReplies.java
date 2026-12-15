package com.uxplima.chat.adapter.outbound.storage;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.uxplima.chat.application.port.QuickReplyStore;

public final class SqlQuickReplies implements QuickReplyStore, PlayerCache {

    private final Writes writes;
    private final String table;
    private final Map<UUID, List<String>> loaded = new ConcurrentHashMap<>();

    SqlQuickReplies(Writes writes, String table) {
        this.writes = Objects.requireNonNull(writes, "writes");
        this.table = Objects.requireNonNull(table, "table");
    }

    @Override
    public void load(UUID player) {
        loaded.put(
                player,
                List.copyOf(writes.database()
                        .transaction(sql -> sql.query(
                                "SELECT body FROM " + table + " WHERE owner_id = ? ORDER BY slot",
                                statement -> statement.setString(1, player.toString()),
                                row -> row.getString("body")))));
    }

    @Override
    public void unload(UUID player) {
        loaded.remove(player);
    }

    @Override
    public List<String> of(UUID owner) {
        return loaded.getOrDefault(owner, List.of());
    }

    @Override
    public void save(UUID owner, List<String> replies) {
        List<String> copy = List.copyOf(replies);
        if (loaded.containsKey(owner)) {
            loaded.put(owner, copy);
        }
        writes.later("the quick replies of " + owner, sql -> {
            sql.update(
                    "DELETE FROM " + table + " WHERE owner_id = ?",
                    statement -> statement.setString(1, owner.toString()));
            for (int slot = 0; slot < copy.size(); slot++) {
                int at = slot;
                sql.update("INSERT INTO " + table + " (owner_id, slot, body) VALUES (?, ?, ?)", statement -> {
                    statement.setString(1, owner.toString());
                    statement.setInt(2, at);
                    statement.setString(3, copy.get(at));
                });
            }
        });
    }
}
