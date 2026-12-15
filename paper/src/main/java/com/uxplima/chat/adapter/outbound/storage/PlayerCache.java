package com.uxplima.chat.adapter.outbound.storage;

import java.util.UUID;

public interface PlayerCache {

    void load(UUID player);

    void unload(UUID player);
}
