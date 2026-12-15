package com.uxplima.chat.adapter.outbound.storage;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.uxplima.chat.application.port.TagProfileStore;
import com.uxplima.chat.domain.tag.TagId;
import com.uxplima.chat.domain.tag.TagProfile;
import com.uxplima.chat.domain.tag.Worn;
import com.uxplima.uxmlib.storage.sql.TxSql;

public final class SqlTagProfiles implements TagProfileStore, PlayerCache {

    private final Writes writes;
    private final String worn;
    private final String owned;
    private final String favourites;
    private final Map<UUID, TagProfile> loaded = new ConcurrentHashMap<>();

    SqlTagProfiles(Writes writes, String worn, String owned, String favourites) {
        this.writes = Objects.requireNonNull(writes, "writes");
        this.worn = Objects.requireNonNull(worn, "worn");
        this.owned = Objects.requireNonNull(owned, "owned");
        this.favourites = Objects.requireNonNull(favourites, "favourites");
    }

    @Override
    public void load(UUID player) {
        loaded.put(player, read(player));
    }

    @Override
    public void unload(UUID player) {
        loaded.remove(player);
    }

    @Override
    public TagProfile profileOf(UUID player) {
        TagProfile held = loaded.get(player);
        return held != null ? held : read(player);
    }

    @Override
    public void saveProfile(UUID player, TagProfile profile) {
        if (loaded.containsKey(player)) {
            loaded.put(player, profile);
        }
        writes.later("the tags of " + player, sql -> {
            String id = player.toString();
            sql.update("DELETE FROM " + worn + " WHERE player_id = ?", statement -> statement.setString(1, id));
            profile.worn()
                    .ifPresent(held -> sql.update(
                            "INSERT INTO " + worn + " (player_id, tag_id, variant) VALUES (?, ?, ?)", statement -> {
                                statement.setString(1, id);
                                statement.setString(2, held.tag().value());
                                statement.setString(3, held.variant().orElse(""));
                            }));
            replace(sql, owned, id, profile.owned());
            replace(sql, favourites, id, profile.favourites());
        });
    }

    private TagProfile read(UUID player) {
        String id = player.toString();
        return writes.database().transaction(sql -> {
            Optional<Worn> wearing = sql.queryFirst(
                            "SELECT tag_id, variant FROM " + worn + " WHERE player_id = ?",
                            statement -> statement.setString(1, id),
                            row -> Map.entry(row.getString("tag_id"), row.getString("variant")))
                    .filter(row -> TagId.valid(row.getKey()))
                    .map(row -> new Worn(
                            TagId.of(row.getKey()),
                            row.getValue().isEmpty() ? Optional.empty() : Optional.of(row.getValue())));
            return new TagProfile(wearing, ids(sql, owned, id), ids(sql, favourites, id));
        });
    }

    private static Set<TagId> ids(TxSql sql, String table, String player) {
        List<String> rows = sql.query(
                "SELECT tag_id FROM " + table + " WHERE player_id = ?",
                statement -> statement.setString(1, player),
                row -> row.getString("tag_id"));
        Set<TagId> out = new HashSet<>();
        rows.stream().filter(TagId::valid).map(TagId::of).forEach(out::add);
        return out;
    }

    private static void replace(TxSql sql, String table, String player, Set<TagId> ids) {
        sql.update("DELETE FROM " + table + " WHERE player_id = ?", statement -> statement.setString(1, player));
        for (TagId tag : ids) {
            sql.update("INSERT INTO " + table + " (player_id, tag_id) VALUES (?, ?)", statement -> {
                statement.setString(1, player);
                statement.setString(2, tag.value());
            });
        }
    }
}
