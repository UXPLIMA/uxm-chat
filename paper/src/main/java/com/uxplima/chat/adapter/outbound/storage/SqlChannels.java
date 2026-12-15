package com.uxplima.chat.adapter.outbound.storage;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import com.uxplima.chat.application.port.ChannelStore;
import com.uxplima.chat.domain.channel.Channel;
import com.uxplima.chat.domain.channel.ChannelId;

public final class SqlChannels implements ChannelStore {

    private final Writes writes;
    private final String table;

    SqlChannels(Writes writes, String table) {
        this.writes = Objects.requireNonNull(writes, "writes");
        this.table = Objects.requireNonNull(table, "table");
    }

    @Override
    public List<Channel> all() {
        List<Channel> channels = new ArrayList<>();
        writes.database()
                .transaction(sql -> sql.query(
                        "SELECT channel_id, body FROM " + table,
                        statement -> {},
                        row -> Map.entry(row.getString("channel_id"), row.getString("body"))))
                .forEach(row -> {
                    try {
                        channels.add(ChannelJson.read(row.getKey(), row.getValue()));
                    } catch (RuntimeException unreadable) {
                        writes.logger()
                                .warn(
                                        "The channel {} cannot be read and is skipped: {}",
                                        row.getKey(),
                                        unreadable.getMessage());
                    }
                });
        return channels;
    }

    @Override
    public void save(Channel channel) {
        String upsert = writes.database().dialect().upsert(table, "channel_id", List.of("channel_id", "body"));
        String body = ChannelJson.write(channel);
        writes.now(
                "the channel " + channel.id(),
                sql -> sql.update(upsert, statement -> {
                    statement.setString(1, channel.id().value());
                    statement.setString(2, body);
                }));
    }

    @Override
    public void delete(ChannelId id) {
        writes.now(
                "the channel " + id,
                sql -> sql.update(
                        "DELETE FROM " + table + " WHERE channel_id = ?",
                        statement -> statement.setString(1, id.value())));
    }

    public boolean empty() {
        return writes.database()
                        .transaction(sql -> sql.queryFirst(
                                "SELECT COUNT(*) AS n FROM " + table, statement -> {}, row -> row.getLong("n")))
                        .orElse(0L)
                == 0L;
    }
}
