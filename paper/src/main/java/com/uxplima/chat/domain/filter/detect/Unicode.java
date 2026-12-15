package com.uxplima.chat.domain.filter.detect;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import com.uxplima.chat.domain.filter.Detection;
import com.uxplima.chat.domain.filter.Detector;
import com.uxplima.chat.domain.filter.FilterContext;
import com.uxplima.chat.domain.filter.Rewrite;
import com.uxplima.chat.domain.filter.Rule;
import com.uxplima.chat.domain.filter.Span;

public record Unicode(Rule rule, Set<Category> categories, double maxForeignRatio) implements Detector {

    public enum Category {
        INVISIBLE,
        DIRECTION,
        ZALGO,
        FULL_WIDTH
    }

    public Unicode {
        categories = categories.isEmpty() ? Set.of() : Set.copyOf(EnumSet.copyOf(categories));
    }

    @Override
    public String name() {
        return "unicode";
    }

    @Override
    public Optional<Detection> inspect(FilterContext context) {
        String text = context.text();
        List<Span> found = new ArrayList<>();
        int letters = 0;
        int foreign = 0;
        int marksInRow = 0;
        for (int at = 0; at < text.length(); at++) {
            char c = text.charAt(at);
            int type = Character.getType(c);
            boolean mark = type == Character.NON_SPACING_MARK || type == Character.ENCLOSING_MARK;
            marksInRow = mark ? marksInRow + 1 : 0;
            if (Character.isLetter(c)) {
                letters++;
                if (Character.UnicodeScript.of(c) != Character.UnicodeScript.LATIN) {
                    foreign++;
                }
            }
            if (caught(c, type, marksInRow)) {
                found.add(new Span(at, at + 1));
            }
        }
        if (letters > 0 && maxForeignRatio < 1 && (double) foreign / letters > maxForeignRatio) {
            return Optional.of(Detection.whole(name(), rule, "foreign characters"));
        }
        if (found.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(
                new Detection(name(), rule.action(), found, rule.points(), "hidden characters", "", Rewrite.NONE));
    }

    private boolean caught(char c, int type, int marksInRow) {
        if (categories.contains(Category.INVISIBLE)
                && ((type == Character.FORMAT && !isDirection(c)) || c == 0x3164 || c == 0x115F || c == 0x2800)) {
            return true;
        }
        if (categories.contains(Category.DIRECTION) && isDirection(c)) {
            return true;
        }
        if (categories.contains(Category.ZALGO) && marksInRow > 2) {
            return true;
        }
        return categories.contains(Category.FULL_WIDTH) && c >= 0xFF01 && c <= 0xFF5E;
    }

    private static boolean isDirection(char c) {
        return (c >= 0x202A && c <= 0x202E) || (c >= 0x2066 && c <= 0x2069) || c == 0x200E || c == 0x200F;
    }
}
