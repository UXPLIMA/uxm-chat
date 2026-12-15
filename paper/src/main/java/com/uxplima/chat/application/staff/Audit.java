package com.uxplima.chat.application.staff;

import java.time.Clock;
import java.util.Objects;

import com.uxplima.chat.application.port.ApiEvents;
import com.uxplima.chat.application.port.AuditStore;

public final class Audit {

    private final AuditStore store;
    private final Clock clock;
    private final java.util.function.Consumer<Runnable> async;
    private volatile ApiEvents api = ApiEvents.NONE;

    public Audit(AuditStore store, Clock clock, java.util.function.Consumer<Runnable> async) {
        this.store = Objects.requireNonNull(store, "store");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.async = Objects.requireNonNull(async, "async");
    }

    public void api(ApiEvents events) {
        this.api = Objects.requireNonNull(events, "events");
    }

    public void record(String staff, String action, String target, String detail) {
        api.staffAction(staff, action, target, detail);
        AuditStore.Entry entry = new AuditStore.Entry(clock.instant(), staff, action, target, detail);
        async.accept(() -> store.record(entry));
    }
}
