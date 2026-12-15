package com.uxplima.chat.adapter.outbound.storage;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.chat.application.port.AuditStore;

public final class SqlAudit implements AuditStore {

    private static final int DETAIL_LIMIT = 512;

    private final Writes writes;
    private final String table;

    SqlAudit(Writes writes, String table) {
        this.writes = Objects.requireNonNull(writes, "writes");
        this.table = Objects.requireNonNull(table, "table");
    }

    @Override
    public void record(Entry entry) {
        String detail =
                entry.detail().length() > DETAIL_LIMIT ? entry.detail().substring(0, DETAIL_LIMIT) : entry.detail();
        writes.now(
                "a staff action of " + entry.staff(),
                sql -> sql.update(
                        "INSERT INTO " + table + " (done_at, staff, action, target, detail) VALUES (?, ?, ?, ?, ?)",
                        statement -> {
                            statement.setLong(1, entry.at().toEpochMilli());
                            statement.setString(2, cut(entry.staff(), 32));
                            statement.setString(3, cut(entry.action(), 32));
                            statement.setString(4, cut(entry.target(), 64));
                            statement.setString(5, detail);
                        }));
    }

    @Override
    public List<Entry> recent(Optional<String> target, int page, int pageSize) {
        String where = target.isPresent() ? " WHERE target = ?" : "";
        return writes.database()
                .transaction(sql -> sql.query(
                        "SELECT done_at, staff, action, target, detail FROM " + table + where
                                + " ORDER BY done_at DESC LIMIT ? OFFSET ?",
                        statement -> {
                            int at = 1;
                            if (target.isPresent()) {
                                statement.setString(at++, target.get());
                            }
                            statement.setInt(at++, pageSize);
                            statement.setInt(at, Math.max(0, page) * pageSize);
                        },
                        row -> new Entry(
                                Instant.ofEpochMilli(row.getLong("done_at")),
                                row.getString("staff"),
                                row.getString("action"),
                                row.getString("target"),
                                row.getString("detail"))));
    }

    @Override
    public int sweep(Instant before) {
        return writes.database()
                .transaction(sql -> sql.update(
                        "DELETE FROM " + table + " WHERE done_at < ?",
                        statement -> statement.setLong(1, before.toEpochMilli())));
    }

    private static String cut(String text, int limit) {
        return text.length() > limit ? text.substring(0, limit) : text;
    }
}
