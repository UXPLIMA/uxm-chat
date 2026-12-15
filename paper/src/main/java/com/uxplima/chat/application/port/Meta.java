package com.uxplima.chat.application.port;

import java.util.Optional;

public interface Meta {

    String prefix(Chatter chatter);

    String suffix(Chatter chatter);

    Optional<String> value(Chatter chatter, String key);
}
