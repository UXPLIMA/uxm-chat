package com.uxplima.chat.application.port;

import java.util.Optional;
import java.util.UUID;

public interface NickStore {

    Optional<String> of(UUID player);

    Optional<UUID> holderOf(String key);

    void save(UUID player, String source, String key);

    void clear(UUID player);
}
