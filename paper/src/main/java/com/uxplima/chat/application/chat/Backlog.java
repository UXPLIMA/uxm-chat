package com.uxplima.chat.application.chat;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;

import com.uxplima.chat.application.port.Chatter;
import com.uxplima.chat.domain.line.LineId;

public final class Backlog implements LineObserver {

    private static final int KEPT = 100;

    private final Readers readers;
    private final Supplier<ChatRules> rules;
    private final AtomicReference<List<Prepared>> lines = new AtomicReference<>(List.of());

    public Backlog(Readers readers, Supplier<ChatRules> rules) {
        this.readers = Objects.requireNonNull(readers, "readers");
        this.rules = Objects.requireNonNull(rules, "rules");
    }

    @Override
    public void delivered(Prepared line, List<Chatter> to, boolean local) {
        if (!line.channel().isNetwork()) {
            return;
        }
        lines.updateAndGet(kept -> Recent.with(kept, line, KEPT));
    }

    public void forget(LineId id) {
        lines.updateAndGet(kept ->
                kept.stream().filter(line -> !line.line().id().equals(id)).toList());
    }

    public void clear() {
        lines.set(List.of());
    }

    public List<Prepared> readableBy(Chatter reader, Instant from, Instant until, int max) {
        List<Prepared> said = Objects.requireNonNull(lines.get(), "lines");
        ChatRules current = rules.get();
        List<Prepared> out = new ArrayList<>();
        for (int at = said.size() - 1; at >= 0 && out.size() < max; at--) {
            Prepared line = said.get(at);
            Instant sentAt = line.line().sentAt();
            if (sentAt.isBefore(from) || !sentAt.isBefore(until)) {
                continue;
            }
            boolean reads =
                    readers
                            .of(line.channel(), current.channels(), line.line().sender(), null, current.worlds())
                            .stream()
                            .anyMatch(chatter -> chatter.id().equals(reader.id()));
            if (reads) {
                out.addFirst(line);
            }
        }
        return List.copyOf(out);
    }
}
