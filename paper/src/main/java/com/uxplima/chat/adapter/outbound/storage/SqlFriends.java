package com.uxplima.chat.adapter.outbound.storage;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;

import com.uxplima.chat.application.port.FriendStore;
import com.uxplima.chat.domain.social.FriendRequest;
import com.uxplima.chat.domain.social.Friendship;
import com.uxplima.uxmlib.storage.sql.TxSql;

public final class SqlFriends implements FriendStore, PlayerCache {

    private final Writes writes;
    private final String friends;
    private final String requests;
    private final Clock clock;
    private final Map<UUID, Set<UUID>> loaded = new ConcurrentHashMap<>();
    private volatile BiConsumer<UUID[], Boolean> changed = (pair, friends) -> {};

    SqlFriends(Writes writes, String friends, String requests, Clock clock) {
        this.writes = Objects.requireNonNull(writes, "writes");
        this.friends = Objects.requireNonNull(friends, "friends");
        this.requests = Objects.requireNonNull(requests, "requests");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    @Override
    public void load(UUID player) {
        Set<UUID> ids = ConcurrentHashMap.newKeySet();
        friendsOf(player).forEach(friendship -> ids.add(friendship.friend()));
        loaded.put(player, ids);
    }

    @Override
    public void unload(UUID player) {
        loaded.remove(player);
    }

    @Override
    public List<Friendship> friendsOf(UUID owner) {
        return writes.database()
                .transaction(sql -> sql.query(
                        "SELECT friend_id, since_at, favourite FROM " + friends + " WHERE owner_id = ?",
                        statement -> statement.setString(1, owner.toString()),
                        row -> new Friendship(
                                owner,
                                UUID.fromString(row.getString("friend_id")),
                                Instant.ofEpochMilli(row.getLong("since_at")),
                                row.getInt("favourite") != 0)));
    }

    @Override
    public List<UUID> friendOf(UUID player) {
        return writes.database()
                .transaction(sql -> sql.query(
                        "SELECT owner_id FROM " + friends + " WHERE friend_id = ?",
                        statement -> statement.setString(1, player.toString()),
                        row -> UUID.fromString(row.getString("owner_id"))));
    }

    @Override
    public boolean friends(UUID first, UUID second) {
        Set<UUID> held = loaded.get(first);
        if (held != null) {
            return held.contains(second);
        }
        return writes.database()
                .transaction(sql -> sql.queryFirst(
                        "SELECT 1 AS found FROM " + friends + " WHERE owner_id = ? AND friend_id = ?",
                        statement -> {
                            statement.setString(1, first.toString());
                            statement.setString(2, second.toString());
                        },
                        row -> row.getInt("found")))
                .isPresent();
    }

    public void onChange(BiConsumer<UUID[], Boolean> told) {
        this.changed = Objects.requireNonNull(told, "told");
    }

    public void heard(UUID first, UUID second, boolean friends) {
        hold(first, second, friends);
        hold(second, first, friends);
    }

    @Override
    public void befriend(UUID first, UUID second) {
        hold(first, second, true);
        hold(second, first, true);
        changed.accept(new UUID[] {first, second}, true);
        long now = clock.millis();
        writes.later("the friendship of " + first + " and " + second, sql -> {
            for (UUID[] pair : new UUID[][] {{first, second}, {second, first}}) {
                sql.update("DELETE FROM " + friends + " WHERE owner_id = ? AND friend_id = ?", statement -> {
                    statement.setString(1, pair[0].toString());
                    statement.setString(2, pair[1].toString());
                });
                sql.update(
                        "INSERT INTO " + friends + " (owner_id, friend_id, since_at, favourite) VALUES (?, ?, ?, 0)",
                        statement -> {
                            statement.setString(1, pair[0].toString());
                            statement.setString(2, pair[1].toString());
                            statement.setLong(3, now);
                        });
            }
            dropBoth(sql, first, second);
        });
    }

    @Override
    public void unfriend(UUID first, UUID second) {
        hold(first, second, false);
        hold(second, first, false);
        changed.accept(new UUID[] {first, second}, false);
        writes.later(
                "the friendship of " + first + " and " + second,
                sql -> sql.update(
                        "DELETE FROM " + friends + " WHERE (owner_id = ? AND friend_id = ?)"
                                + " OR (owner_id = ? AND friend_id = ?)",
                        statement -> {
                            statement.setString(1, first.toString());
                            statement.setString(2, second.toString());
                            statement.setString(3, second.toString());
                            statement.setString(4, first.toString());
                        }));
    }

    @Override
    public void favourite(UUID owner, UUID friend, boolean favourite) {
        writes.later(
                "a favourite of " + owner,
                sql -> sql.update(
                        "UPDATE " + friends + " SET favourite = ? WHERE owner_id = ? AND friend_id = ?", statement -> {
                            statement.setInt(1, favourite ? 1 : 0);
                            statement.setString(2, owner.toString());
                            statement.setString(3, friend.toString());
                        }));
    }

    @Override
    public Optional<FriendRequest> request(UUID from, UUID to) {
        return writes.database()
                .transaction(sql -> sql.queryFirst(
                        "SELECT sent_at FROM " + requests + " WHERE from_id = ? AND to_id = ?",
                        statement -> {
                            statement.setString(1, from.toString());
                            statement.setString(2, to.toString());
                        },
                        row -> new FriendRequest(from, to, Instant.ofEpochMilli(row.getLong("sent_at")))));
    }

    @Override
    public List<FriendRequest> requestsTo(UUID to) {
        return writes.database()
                .transaction(sql -> sql.query(
                        "SELECT from_id, sent_at FROM " + requests + " WHERE to_id = ? ORDER BY sent_at",
                        statement -> statement.setString(1, to.toString()),
                        row -> new FriendRequest(
                                UUID.fromString(row.getString("from_id")),
                                to,
                                Instant.ofEpochMilli(row.getLong("sent_at")))));
    }

    @Override
    public void request(FriendRequest request) {
        writes.now("a friend request of " + request.from(), sql -> {
            dropOne(sql, request.from(), request.to());
            sql.update("INSERT INTO " + requests + " (from_id, to_id, sent_at) VALUES (?, ?, ?)", statement -> {
                statement.setString(1, request.from().toString());
                statement.setString(2, request.to().toString());
                statement.setLong(3, request.sentAt().toEpochMilli());
            });
        });
    }

    @Override
    public void dropRequest(UUID from, UUID to) {
        writes.now("a friend request of " + from, sql -> dropOne(sql, from, to));
    }

    private void hold(UUID owner, UUID friend, boolean add) {
        Set<UUID> held = loaded.get(owner);
        if (held == null) {
            return;
        }
        if (add) {
            held.add(friend);
        } else {
            held.remove(friend);
        }
    }

    private void dropBoth(TxSql sql, UUID first, UUID second) {
        dropOne(sql, first, second);
        dropOne(sql, second, first);
    }

    private void dropOne(TxSql sql, UUID from, UUID to) {
        sql.update("DELETE FROM " + requests + " WHERE from_id = ? AND to_id = ?", statement -> {
            statement.setString(1, from.toString());
            statement.setString(2, to.toString());
        });
    }
}
