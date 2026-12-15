package com.uxplima.chat.application.port;

import java.util.UUID;

import com.uxplima.chat.domain.game.Round;

public interface GameBus {

    void started(Round round);

    void claim(UUID round, UUID player, String name);

    void won(UUID round, UUID player, String name, String answer, long millis, boolean continuing);

    void ended(UUID round, String answer);
}
