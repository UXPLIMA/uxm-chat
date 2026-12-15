package com.uxplima.chat.adapter.outbound.storage;

import java.time.Instant;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.chat.application.port.SnapshotStore;
import com.uxplima.chat.domain.snapshot.Snapshot;
import com.uxplima.chat.domain.snapshot.SnapshotKind;

public final class SqlSnapshots implements SnapshotStore {

    private final Writes writes;
    private final String table;

    SqlSnapshots(Writes writes, String table) {
        this.writes = Objects.requireNonNull(writes, "writes");
        this.table = Objects.requireNonNull(table, "table");
    }

    @Override
    public void save(Snapshot snapshot) {
        writes.now(
                "a snapshot of " + snapshot.ownerName(),
                sql -> sql.update(
                        "INSERT INTO " + table
                                + " (id, owner_id, owner_name, kind, body, expires_at) VALUES (?, ?, ?, ?, ?, ?)",
                        statement -> {
                            statement.setString(1, snapshot.id().toString());
                            statement.setString(2, snapshot.owner().toString());
                            statement.setString(3, snapshot.ownerName());
                            statement.setString(4, snapshot.kind().name());
                            statement.setString(5, snapshot.body());
                            statement.setLong(6, snapshot.expires().toEpochMilli());
                        }));
    }

    @Override
    public Optional<Snapshot> find(UUID id) {
        return writes.database()
                .transaction(sql -> sql.queryFirst(
                        "SELECT owner_id, owner_name, kind, body, expires_at FROM " + table + " WHERE id = ?",
                        statement -> statement.setString(1, id.toString()),
                        row -> new Snapshot(
                                id,
                                UUID.fromString(row.getString("owner_id")),
                                row.getString("owner_name"),
                                SnapshotKind.valueOf(row.getString("kind").toUpperCase(Locale.ROOT)),
                                row.getString("body"),
                                Instant.ofEpochMilli(row.getLong("expires_at")))));
    }

    @Override
    public void purge(Instant now) {
        writes.database()
                .transaction(sql -> sql.update(
                        "DELETE FROM " + table + " WHERE expires_at < ?",
                        statement -> statement.setLong(1, now.toEpochMilli())));
    }
}
