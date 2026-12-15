package com.uxplima.chat.adapter.outbound.storage;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import com.uxplima.chat.application.port.TagStore;
import com.uxplima.chat.domain.tag.Tag;
import com.uxplima.chat.domain.tag.TagId;

public final class SqlTags implements TagStore {

    private final Writes writes;
    private final String table;

    SqlTags(Writes writes, String table) {
        this.writes = Objects.requireNonNull(writes, "writes");
        this.table = Objects.requireNonNull(table, "table");
    }

    @Override
    public List<Tag> all() {
        List<Tag> tags = new ArrayList<>();
        writes.database()
                .transaction(sql -> sql.query(
                        "SELECT tag_id, body FROM " + table,
                        statement -> {},
                        row -> Map.entry(row.getString("tag_id"), row.getString("body"))))
                .forEach(row -> {
                    try {
                        tags.add(TagJson.read(row.getKey(), row.getValue()));
                    } catch (RuntimeException unreadable) {
                        writes.logger()
                                .warn(
                                        "The tag {} cannot be read and is skipped: {}",
                                        row.getKey(),
                                        unreadable.getMessage());
                    }
                });
        return tags;
    }

    @Override
    public void save(Tag tag) {
        String upsert = writes.database().dialect().upsert(table, "tag_id", List.of("tag_id", "body"));
        String body = TagJson.write(tag);
        writes.now(
                "the tag " + tag.id(),
                sql -> sql.update(upsert, statement -> {
                    statement.setString(1, tag.id().value());
                    statement.setString(2, body);
                }));
    }

    @Override
    public void delete(TagId id) {
        writes.now(
                "the tag " + id,
                sql -> sql.update(
                        "DELETE FROM " + table + " WHERE tag_id = ?", statement -> statement.setString(1, id.value())));
    }
}
