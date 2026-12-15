package com.uxplima.chat.domain.filter.detect;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.uxplima.chat.domain.filter.Detection;
import com.uxplima.chat.domain.filter.Detector;
import com.uxplima.chat.domain.filter.FilterContext;
import com.uxplima.chat.domain.filter.Rule;
import com.uxplima.chat.domain.filter.Span;

public record Phone(Rule rule) implements Detector {

    private static final Pattern NUMBER = Pattern.compile("\\+?\\d(?:[\\s.()-]*\\d){9,14}");

    @Override
    public String name() {
        return "phone";
    }

    @Override
    public Optional<Detection> inspect(FilterContext context) {
        List<Span> found = new ArrayList<>();
        Matcher matcher = NUMBER.matcher(context.text());
        while (matcher.find()) {
            found.add(new Span(matcher.start(), matcher.end()));
        }
        return found.isEmpty() ? Optional.empty() : Optional.of(Detection.spans(name(), rule, found, "phone number"));
    }
}
