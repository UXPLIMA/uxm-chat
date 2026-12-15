package com.uxplima.chat.domain.filter.detect;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

import com.uxplima.chat.domain.filter.Detection;
import com.uxplima.chat.domain.filter.Detector;
import com.uxplima.chat.domain.filter.FilterContext;
import com.uxplima.chat.domain.filter.Rule;

public record SpamRate(Rule rule, int lines, Duration window) implements Detector {

    @Override
    public String name() {
        return "spam";
    }

    @Override
    public Optional<Detection> inspect(FilterContext context) {
        Instant since = context.now().minus(window);
        long recent =
                context.ownTimes().stream().filter(time -> time.isAfter(since)).count();
        return recent + 1 >= lines ? Optional.of(Detection.whole(name(), rule, "too fast")) : Optional.empty();
    }
}
