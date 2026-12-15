package com.uxplima.chat.adapter.outbound.storage;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

import com.uxplima.chat.application.port.GameScoreStore;

public final class SqlGameScores implements GameScoreStore {

    private final Writes writes;
    private final String table;

    SqlGameScores(Writes writes, String table) {
        this.writes = Objects.requireNonNull(writes, "writes");
        this.table = Objects.requireNonNull(table, "table");
    }

    @Override
    public Score win(UUID player, String name, boolean continuing) {
        String upsert = writes.database()
                .dialect()
                .upsert(table, "player_id", List.of("player_id", "name", "wins", "streak", "best_streak"));
        return writes.database().transaction(sql -> {
            Score before = sql.queryFirst(
                            "SELECT name, wins, streak, best_streak FROM " + table + " WHERE player_id = ?",
                            statement -> statement.setString(1, player.toString()),
                            row -> new Score(
                                    player,
                                    row.getString("name"),
                                    row.getInt("wins"),
                                    row.getInt("streak"),
                                    row.getInt("best_streak")))
                    .orElse(new Score(player, name, 0, 0, 0));
            int streak = continuing ? before.streak() + 1 : 1;
            Score after = new Score(player, name, before.wins() + 1, streak, Math.max(streak, before.bestStreak()));
            sql.update(upsert, statement -> {
                statement.setString(1, player.toString());
                statement.setString(2, name);
                statement.setInt(3, after.wins());
                statement.setInt(4, after.streak());
                statement.setInt(5, after.bestStreak());
            });
            return after;
        });
    }

    @Override
    public List<Score> top(int count) {
        return writes.database()
                .transaction(sql -> sql.query(
                        "SELECT player_id, name, wins, streak, best_streak FROM " + table
                                + " ORDER BY wins DESC LIMIT ?",
                        statement -> statement.setInt(1, count),
                        row -> new Score(
                                UUID.fromString(row.getString("player_id")),
                                row.getString("name"),
                                row.getInt("wins"),
                                row.getInt("streak"),
                                row.getInt("best_streak"))));
    }
}
