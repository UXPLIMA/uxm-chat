package com.uxplima.chat.adapter.outbound.storage;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.chat.application.port.NameIndex;
import com.uxplima.chat.domain.account.AccountKind;
import com.uxplima.chat.domain.account.NameRecord;

public final class SqlNames implements NameIndex {

    private static final List<String> COLUMNS = List.of("player_id", "name", "name_key", "kind", "last_seen", "server");

    private final Writes writes;
    private final String table;

    SqlNames(Writes writes, String table) {
        this.writes = Objects.requireNonNull(writes, "writes");
        this.table = Objects.requireNonNull(table, "table");
    }

    @Override
    public void record(NameRecord record) {
        String upsert = writes.database().dialect().upsert(table, "player_id", COLUMNS);
        writes.later("the name of " + record.id(), sql -> {
            sql.update("UPDATE " + table + " SET name_key = ? WHERE name_key = ? AND player_id <> ?", statement -> {
                statement.setString(1, "");
                statement.setString(2, record.key());
                statement.setString(3, record.id().toString());
            });
            sql.update(upsert, statement -> {
                statement.setString(1, record.id().toString());
                statement.setString(2, record.name());
                statement.setString(3, record.key());
                statement.setString(4, record.kind().name());
                statement.setLong(5, record.lastSeen().toEpochMilli());
                statement.setString(6, record.server());
            });
        });
    }

    @Override
    public Optional<NameRecord> byName(String name) {
        return writes.database()
                .transaction(sql -> sql.queryFirst(
                        "SELECT * FROM " + table + " WHERE name_key = ? ORDER BY last_seen DESC",
                        statement -> statement.setString(1, NameRecord.keyOf(name)),
                        SqlNames::row));
    }

    @Override
    public Optional<NameRecord> byId(UUID id) {
        return writes.database()
                .transaction(sql -> sql.queryFirst(
                        "SELECT * FROM " + table + " WHERE player_id = ?",
                        statement -> statement.setString(1, id.toString()),
                        SqlNames::row));
    }

    @Override
    public List<String> startingWith(String prefix, int limit) {
        return writes
                .database()
                .transaction(sql -> sql.query(
                        "SELECT name FROM " + table + " WHERE name_key LIKE ? ORDER BY last_seen DESC",
                        statement ->
                                statement.setString(1, NameRecord.keyOf(prefix).replace("%", "") + "%"),
                        row -> row.getString("name")))
                .stream()
                .limit(limit)
                .toList();
    }

    private static NameRecord row(ResultSet row) throws SQLException {
        return new NameRecord(
                UUID.fromString(row.getString("player_id")),
                row.getString("name"),
                AccountKind.valueOf(row.getString("kind")),
                Instant.ofEpochMilli(row.getLong("last_seen")),
                row.getString("server"));
    }
}
