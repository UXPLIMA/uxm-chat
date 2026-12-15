package com.uxplima.chat.domain.filter.detect;

import java.util.List;
import java.util.Optional;

import com.uxplima.chat.domain.filter.Detection;
import com.uxplima.chat.domain.filter.Detector;
import com.uxplima.chat.domain.filter.FilterAction;
import com.uxplima.chat.domain.filter.FilterContext;
import com.uxplima.chat.domain.filter.Rewrite;
import com.uxplima.chat.domain.filter.Rule;

public record Caps(Rule rule, int minLetters, double maxRatio) implements Detector {

    @Override
    public String name() {
        return "caps";
    }

    @Override
    public Optional<Detection> inspect(FilterContext context) {
        String text = context.text();
        int letters = 0;
        int capitals = 0;
        for (int at = 0; at < text.length(); at++) {
            char c = text.charAt(at);
            if (Character.isLetter(c)) {
                letters++;
                if (Character.isUpperCase(c)) {
                    capitals++;
                }
            }
        }
        if (letters < minLetters || (double) capitals / letters <= maxRatio) {
            return Optional.empty();
        }
        Rewrite rewrite = rule.action() == FilterAction.CENSOR ? Rewrite.LOWER_CASE : Rewrite.NONE;
        return Optional.of(new Detection(name(), rule.action(), List.of(), rule.points(), "capitals", "*", rewrite));
    }
}
