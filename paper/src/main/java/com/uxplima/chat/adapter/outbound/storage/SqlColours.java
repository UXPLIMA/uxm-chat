package com.uxplima.chat.adapter.outbound.storage;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

import com.uxplima.chat.application.port.ColourStore;
import com.uxplima.chat.domain.colour.ColourChoice;
import com.uxplima.chat.domain.colour.Modifier;

public final class SqlColours implements ColourStore, PlayerCache {

    private final Writes writes;
    private final String table;
    private final Map<UUID, ColourChoice> loaded = new ConcurrentHashMap<>();

    SqlColours(Writes writes, String table) {
        this.writes = Objects.requireNonNull(writes, "writes");
        this.table = Objects.requireNonNull(table, "table");
    }

    @Override
    public void load(UUID player) {
        writes.database()
                .transaction(sql -> sql.queryFirst(
                        "SELECT preset, hex, modifiers FROM " + table + " WHERE player_id = ?",
                        statement -> statement.setString(1, player.toString()),
                        row -> new ColourChoice(
                                text(row.getString("preset")),
                                text(row.getString("hex")),
                                modifiers(row.getString("modifiers")))))
                .ifPresent(choice -> loaded.put(player, choice));
    }

    @Override
    public void unload(UUID player) {
        loaded.remove(player);
    }

    @Override
    public ColourChoice choiceOf(UUID player) {
        return loaded.getOrDefault(player, ColourChoice.none());
    }

    @Override
    public void saveChoice(UUID player, ColourChoice choice) {
        loaded.put(player, choice);
        if (choice.empty()) {
            writes.later(
                    "the colour of " + player,
                    sql -> sql.update(
                            "DELETE FROM " + table + " WHERE player_id = ?",
                            statement -> statement.setString(1, player.toString())));
            return;
        }
        String upsert = writes.database()
                .dialect()
                .upsert(table, "player_id", List.of("player_id", "preset", "hex", "modifiers"));
        String modifiers =
                choice.modifiers().stream().map(Modifier::name).sorted().collect(Collectors.joining(","));
        writes.later(
                "the colour of " + player,
                sql -> sql.update(upsert, statement -> {
                    statement.setString(1, player.toString());
                    statement.setString(2, choice.preset().orElse(""));
                    statement.setString(3, choice.hex().orElse(""));
                    statement.setString(4, modifiers);
                }));
    }

    private static Optional<String> text(String value) {
        return value == null || value.isEmpty() ? Optional.empty() : Optional.of(value);
    }

    private static Set<Modifier> modifiers(String written) {
        Set<Modifier> out = EnumSet.noneOf(Modifier.class);
        Arrays.stream(written.split(",")).filter(name -> !name.isBlank()).forEach(name -> {
            try {
                out.add(Modifier.valueOf(name));
            } catch (IllegalArgumentException unknown) {
                // ignored
            }
        });
        return out;
    }
}
