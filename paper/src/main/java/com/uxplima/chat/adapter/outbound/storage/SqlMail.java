package com.uxplima.chat.adapter.outbound.storage;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

import com.uxplima.chat.application.port.MailStore;
import com.uxplima.chat.domain.social.Mail;

public final class SqlMail implements MailStore {

    private static final String COLUMNS = "mail_id, from_id, from_name, to_id, body, sent_at, was_read, queued";

    private final Writes writes;
    private final String table;

    SqlMail(Writes writes, String table) {
        this.writes = Objects.requireNonNull(writes, "writes");
        this.table = Objects.requireNonNull(table, "table");
    }

    @Override
    public void send(Mail mail) {
        writes.now(
                "a letter to " + mail.to(),
                sql -> sql.update("INSERT INTO " + table + " (" + COLUMNS + ") VALUES (?, ?, ?, ?, ?, ?, ?, ?)", s -> {
                    s.setString(1, mail.id().toString());
                    s.setString(2, mail.from().toString());
                    s.setString(3, mail.fromName());
                    s.setString(4, mail.to().toString());
                    s.setString(5, mail.body());
                    s.setLong(6, mail.sentAt().toEpochMilli());
                    s.setInt(7, mail.read() ? 1 : 0);
                    s.setInt(8, mail.queued() ? 1 : 0);
                }));
    }

    @Override
    public List<Mail> inbox(UUID owner, int page, int pageSize) {
        return writes.database()
                .transaction(sql -> sql.query(
                        "SELECT " + COLUMNS + " FROM " + table
                                + " WHERE to_id = ? AND queued = 0 ORDER BY sent_at DESC LIMIT ? OFFSET ?",
                        s -> {
                            s.setString(1, owner.toString());
                            s.setInt(2, pageSize);
                            s.setInt(3, Math.max(0, page) * pageSize);
                        },
                        SqlMail::read));
    }

    @Override
    public int unread(UUID owner) {
        return count(owner, " AND was_read = 0");
    }

    @Override
    public int count(UUID owner) {
        return count(owner, "");
    }

    @Override
    public int queued(UUID owner) {
        return writes.database()
                .transaction(sql -> sql.queryFirst(
                                "SELECT COUNT(*) AS n FROM " + table + " WHERE to_id = ? AND queued = 1",
                                s -> s.setString(1, owner.toString()),
                                row -> row.getInt("n"))
                        .orElse(0));
    }

    @Override
    public List<Mail> takeQueued(UUID owner) {
        return writes.database().transaction(sql -> {
            List<Mail> queued = sql.query(
                    "SELECT " + COLUMNS + " FROM " + table + " WHERE to_id = ? AND queued = 1 ORDER BY sent_at",
                    s -> s.setString(1, owner.toString()),
                    SqlMail::read);
            sql.update(
                    "DELETE FROM " + table + " WHERE to_id = ? AND queued = 1", s -> s.setString(1, owner.toString()));
            return queued;
        });
    }

    @Override
    public void markRead(UUID owner) {
        writes.later(
                "the inbox of " + owner,
                sql -> sql.update(
                        "UPDATE " + table + " SET was_read = 1 WHERE to_id = ? AND queued = 0",
                        s -> s.setString(1, owner.toString())));
    }

    @Override
    public void delete(UUID owner, UUID mail) {
        writes.now(
                "a letter of " + owner,
                sql -> sql.update("DELETE FROM " + table + " WHERE to_id = ? AND mail_id = ?", s -> {
                    s.setString(1, owner.toString());
                    s.setString(2, mail.toString());
                }));
    }

    @Override
    public void clear(UUID owner) {
        writes.now(
                "the inbox of " + owner,
                sql -> sql.update(
                        "DELETE FROM " + table + " WHERE to_id = ? AND queued = 0",
                        s -> s.setString(1, owner.toString())));
    }

    @Override
    public int sweep(Instant before) {
        return writes.database()
                .transaction(sql -> sql.update(
                        "DELETE FROM " + table + " WHERE sent_at < ?", s -> s.setLong(1, before.toEpochMilli())));
    }

    private int count(UUID owner, String more) {
        return writes.database()
                .transaction(sql -> sql.queryFirst(
                                "SELECT COUNT(*) AS n FROM " + table + " WHERE to_id = ? AND queued = 0" + more,
                                s -> s.setString(1, owner.toString()),
                                row -> row.getInt("n"))
                        .orElse(0));
    }

    private static Mail read(ResultSet row) throws SQLException {
        return new Mail(
                UUID.fromString(row.getString("mail_id")),
                UUID.fromString(row.getString("from_id")),
                row.getString("from_name"),
                UUID.fromString(row.getString("to_id")),
                row.getString("body"),
                Instant.ofEpochMilli(row.getLong("sent_at")),
                row.getInt("was_read") != 0,
                row.getInt("queued") != 0);
    }
}
