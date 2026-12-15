package com.uxplima.chat.adapter.outbound.storage;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

import com.uxplima.chat.application.port.ChatLogStore;

public final class SqlChatLog implements ChatLogStore {

    private final Writes writes;
    private final String table;

    SqlChatLog(Writes writes, String table) {
        this.writes = Objects.requireNonNull(writes, "writes");
        this.table = Objects.requireNonNull(table, "table");
    }

    @Override
    public void append(Entry entry) {
        writes.later(
                "a chat log line",
                sql -> sql.update(
                        "INSERT INTO " + table + " (line_id, sender_id, sender_name, channel, server, body, said_at)"
                                + " VALUES (?, ?, ?, ?, ?, ?, ?)",
                        statement -> {
                            statement.setString(1, entry.lineId().toString());
                            statement.setString(2, entry.sender().toString());
                            statement.setString(3, entry.senderName());
                            statement.setString(4, entry.channel());
                            statement.setString(5, entry.server());
                            statement.setString(6, entry.text());
                            statement.setLong(7, entry.at().toEpochMilli());
                        }));
    }

    @Override
    public List<Entry> search(Query query) {
        StringBuilder where = new StringBuilder(" WHERE 1 = 1");
        List<Object> values = new ArrayList<>();
        query.sender().ifPresent(sender -> {
            where.append(" AND sender_id = ?");
            values.add(sender.toString());
        });
        query.channel().ifPresent(channel -> {
            where.append(" AND channel = ?");
            values.add(channel);
        });
        query.words().ifPresent(words -> {
            where.append(" AND LOWER(body) LIKE ?");
            values.add("%" + words.toLowerCase(java.util.Locale.ROOT).replace("%", "") + "%");
        });
        query.since().ifPresent(since -> {
            where.append(" AND said_at >= ?");
            values.add(since.toEpochMilli());
        });
        int offset = Math.max(0, query.page()) * query.pageSize();
        String sql = "SELECT * FROM " + table + where + " ORDER BY said_at DESC LIMIT " + query.pageSize() + " OFFSET "
                + offset;
        return writes.database()
                .transaction(tx -> tx.query(
                        sql,
                        statement -> {
                            for (int at = 0; at < values.size(); at++) {
                                Object value = values.get(at);
                                if (value instanceof Long number) {
                                    statement.setLong(at + 1, number);
                                } else {
                                    statement.setString(at + 1, String.valueOf(value));
                                }
                            }
                        },
                        row -> new Entry(
                                UUID.fromString(row.getString("line_id")),
                                UUID.fromString(row.getString("sender_id")),
                                row.getString("sender_name"),
                                row.getString("channel"),
                                row.getString("server"),
                                row.getString("body"),
                                Instant.ofEpochMilli(row.getLong("said_at")))));
    }

    @Override
    public int sweep(Instant before) {
        return writes.database()
                .transaction(sql -> sql.update(
                        "DELETE FROM " + table + " WHERE said_at < ?",
                        statement -> statement.setLong(1, before.toEpochMilli())));
    }
}
