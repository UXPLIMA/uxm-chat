package com.uxplima.chat.application.port;

import java.util.UUID;

public interface ControlBus {

    void broadcast(String text);

    void cleared(String staff);

    void locked(boolean locked, String staff);

    void deleted(UUID lineId);
}
