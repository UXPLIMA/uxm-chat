package com.uxplima.chat.application.port;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public interface AuditStore {

    void record(Entry entry);

    List<Entry> recent(Optional<String> target, int page, int pageSize);

    int sweep(Instant before);

    record Entry(Instant at, String staff, String action, String target, String detail) {

        public Entry {
            Objects.requireNonNull(at, "at");
            Objects.requireNonNull(staff, "staff");
            Objects.requireNonNull(action, "action");
            Objects.requireNonNull(target, "target");
            Objects.requireNonNull(detail, "detail");
        }
    }
}
