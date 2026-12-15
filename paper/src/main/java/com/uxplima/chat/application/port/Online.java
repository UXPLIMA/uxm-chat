package com.uxplima.chat.application.port;

import java.util.Collection;
import java.util.Optional;
import java.util.UUID;

public interface Online {

    Optional<Chatter> byId(UUID id);

    Optional<Chatter> byName(String name);

    Collection<Chatter> all();
}
