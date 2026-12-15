package com.uxplima.chat.domain.filter.detect;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.uxplima.chat.domain.filter.Detection;
import com.uxplima.chat.domain.filter.Detector;
import com.uxplima.chat.domain.filter.FilterContext;
import com.uxplima.chat.domain.filter.Rule;
import com.uxplima.chat.domain.filter.Span;

public record Advert(Rule rule, Set<String> allowedHosts) implements Detector {

    private static final Pattern ADDRESS = Pattern.compile(
            "(?i)(?:https?://)?((?:[a-z0-9-]+\\s*(?:\\.|\\(dot\\)|\\[dot\\]|\\sdot\\s)\\s*)+(?:com|net|org|io|gg|me|tr|co|xyz|club|eu|de|uk|ru|us|info|biz|tk|ml|ga|cf|pro|fun|online|site|store|shop|world|network|games?|mc|craft))\\b(?::\\d{2,5})?"
                    + "|\\b((?:\\d{1,3}\\s*[.,]\\s*){3}\\d{1,3})(?::\\d{2,5})?\\b");

    public Advert {
        allowedHosts = Set.copyOf(
                allowedHosts.stream().map(host -> host.toLowerCase(Locale.ROOT)).toList());
    }

    @Override
    public String name() {
        return "advert";
    }

    @Override
    public Optional<Detection> inspect(FilterContext context) {
        List<Span> found = new ArrayList<>();
        Matcher matcher = ADDRESS.matcher(context.text());
        while (matcher.find()) {
            String host = host(matcher.group(1) != null ? matcher.group(1) : matcher.group(2));
            if (!allowed(host)) {
                found.add(new Span(matcher.start(), matcher.end()));
            }
        }
        return found.isEmpty() ? Optional.empty() : Optional.of(Detection.spans(name(), rule, found, "advertising"));
    }

    private boolean allowed(String host) {
        for (String allowedHost : allowedHosts) {
            if (host.equals(allowedHost) || host.endsWith("." + allowedHost)) {
                return true;
            }
        }
        return false;
    }

    private static String host(String written) {
        return written.toLowerCase(Locale.ROOT)
                .replaceAll("\\(dot\\)|\\[dot\\]|\\sdot\\s", ".")
                .replace(',', '.')
                .replaceAll("\\s+", "");
    }
}
