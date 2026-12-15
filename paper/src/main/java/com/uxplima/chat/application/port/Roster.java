package com.uxplima.chat.application.port;

import java.util.Collection;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public interface Roster {

    Optional<Entry> byName(String name);

    Optional<Entry> byId(UUID id);

    Collection<Entry> all();

    boolean listedElsewhere(UUID id);

    record Entry(UUID id, String name, String server, boolean vanished, boolean staff) {

        public Entry {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(name, "name");
            Objects.requireNonNull(server, "server");
        }
    }
}
