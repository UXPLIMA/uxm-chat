package com.uxplima.chat.application.port;

import java.time.Duration;

public interface Timers {

    void later(Duration delay, Runnable task);
}
