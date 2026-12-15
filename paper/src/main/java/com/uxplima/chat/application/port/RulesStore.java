package com.uxplima.chat.application.port;

import java.util.UUID;

public interface RulesStore {

    int accepted(UUID player);

    void accept(UUID player, int version);
}
