package com.uxplima.chat.adapter.outbound.paper;

import java.time.Duration;
import java.util.Objects;

import com.uxplima.chat.application.port.Timers;
import com.uxplima.uxmlib.scheduler.Scheduler;

public final class PaperTimers implements Timers {

    private final Scheduler scheduler;

    public PaperTimers(Scheduler scheduler) {
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
    }

    @Override
    public void later(Duration delay, Runnable task) {
        scheduler.asyncLater(delay, task);
    }
}
