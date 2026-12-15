package com.uxplima.chat.domain.filter.detect;

import java.util.List;
import java.util.Optional;

import com.uxplima.chat.domain.filter.Detection;
import com.uxplima.chat.domain.filter.Detector;
import com.uxplima.chat.domain.filter.FilterAction;
import com.uxplima.chat.domain.filter.FilterContext;
import com.uxplima.chat.domain.filter.Rewrite;
import com.uxplima.chat.domain.filter.Rule;

public record Whitespace(Rule rule, int maxRun) implements Detector {

    @Override
    public String name() {
        return "whitespace";
    }

    @Override
    public Optional<Detection> inspect(FilterContext context) {
        String text = context.text();
        if (!text.matches("(?s).*\\s{" + (maxRun + 1) + ",}.*")) {
            return Optional.empty();
        }
        Rewrite rewrite = rule.action() == FilterAction.CENSOR ? Rewrite.SQUEEZE_SPACES : Rewrite.NONE;
        return Optional.of(new Detection(name(), rule.action(), List.of(), rule.points(), "spacing", "*", rewrite));
    }
}
