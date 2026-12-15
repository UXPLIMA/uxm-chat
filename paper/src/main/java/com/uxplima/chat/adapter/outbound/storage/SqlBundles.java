package com.uxplima.chat.adapter.outbound.storage;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import com.uxplima.chat.application.port.BundleStore;
import com.uxplima.chat.domain.announce.Bundle;

public final class SqlBundles implements BundleStore {

    private final Writes writes;
    private final String table;

    SqlBundles(Writes writes, String table) {
        this.writes = Objects.requireNonNull(writes, "writes");
        this.table = Objects.requireNonNull(table, "table");
    }

    @Override
    public List<Bundle> all() {
        List<Bundle> bundles = new ArrayList<>();
        writes.database()
                .transaction(sql -> sql.query(
                        "SELECT bundle_id, body FROM " + table,
                        statement -> {},
                        row -> Map.entry(row.getString("bundle_id"), row.getString("body"))))
                .forEach(row -> {
                    try {
                        bundles.add(BundleJson.read(row.getKey(), row.getValue()));
                    } catch (RuntimeException unreadable) {
                        writes.logger()
                                .warn(
                                        "The bundle {} cannot be read and is skipped: {}",
                                        row.getKey(),
                                        unreadable.getMessage());
                    }
                });
        return bundles;
    }

    @Override
    public void save(Bundle bundle) {
        String upsert = writes.database().dialect().upsert(table, "bundle_id", List.of("bundle_id", "body"));
        String body = BundleJson.write(bundle);
        writes.now(
                "the bundle " + bundle.id(),
                sql -> sql.update(upsert, statement -> {
                    statement.setString(1, bundle.id());
                    statement.setString(2, body);
                }));
    }

    @Override
    public void delete(String id) {
        writes.now(
                "the bundle " + id,
                sql -> sql.update(
                        "DELETE FROM " + table + " WHERE bundle_id = ?", statement -> statement.setString(1, id)));
    }
}
