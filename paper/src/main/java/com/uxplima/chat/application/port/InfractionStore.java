package com.uxplima.chat.application.port;

import java.time.Instant;
import java.util.UUID;

public interface InfractionStore {

    Score scoreOf(UUID player);

    void saveScore(UUID player, Score score);

    void clearScore(UUID player);

    record Score(int points, Instant decayedAt) {}
}
