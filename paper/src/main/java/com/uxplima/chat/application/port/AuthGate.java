package com.uxplima.chat.application.port;

import java.util.UUID;

public interface AuthGate {

    boolean loggedIn(UUID player);
}
