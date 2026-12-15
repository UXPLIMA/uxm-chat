package com.uxplima.chat.application.port;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

public interface GameScoreStore {

    Score win(UUID player, String name, boolean continuing);

    List<Score> top(int count);

    record Score(UUID player, String name, int wins, int streak, int bestStreak) {

        public Score {
            Objects.requireNonNull(player, "player");
            Objects.requireNonNull(name, "name");
        }
    }
}
