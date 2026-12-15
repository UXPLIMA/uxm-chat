package com.uxplima.chat.domain.announce;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public sealed interface Gate {

    Gate OPEN = new Open();

    interface Viewer {

        boolean hasPermission(String node);

        String world();

        String gameMode();

        String placeholders(String text);
    }

    boolean test(Viewer viewer);

    static Gate parse(String line) {
        Objects.requireNonNull(line, "line");
        if (line.isBlank()) {
            return OPEN;
        }
        try {
            return any(line);
        } catch (IllegalArgumentException unreadable) {
            return new Unreadable(line.strip());
        }
    }

    private static Gate any(String text) {
        List<Gate> parts = new ArrayList<>();
        for (String part : text.split("\\|\\|", -1)) {
            parts.add(all(part));
        }
        return parts.size() == 1 ? parts.getFirst() : new Any(parts);
    }

    private static Gate all(String text) {
        List<Gate> parts = new ArrayList<>();
        for (String part : text.split("&&", -1)) {
            parts.add(one(part.strip()));
        }
        return parts.size() == 1 ? parts.getFirst() : new All(parts);
    }

    private static Gate one(String text) {
        if (text.isEmpty()) {
            throw new IllegalArgumentException("an empty test");
        }
        if (text.startsWith("!") && !text.startsWith("!=")) {
            return new Not(one(text.substring(1).strip()));
        }
        String lower = text.toLowerCase(Locale.ROOT);
        if (lower.startsWith("permission:")) {
            return new Permission(value(text, "permission:".length()));
        }
        if (lower.startsWith("world:")) {
            return new World(value(text, "world:".length()));
        }
        if (lower.startsWith("gamemode:")) {
            return new GameMode(value(text, "gamemode:".length()).toLowerCase(Locale.ROOT));
        }
        Matcher comparison = Compare.SHAPE.matcher(text);
        if (comparison.matches()) {
            return new Compare(
                    comparison.group(1).strip(),
                    Compare.Op.of(comparison.group(2)),
                    comparison.group(3).strip());
        }
        throw new IllegalArgumentException("not a test: " + text);
    }

    private static String value(String text, int from) {
        String value = text.substring(from).strip();
        if (value.isEmpty()) {
            throw new IllegalArgumentException("nothing after the colon: " + text);
        }
        return value;
    }

    record Open() implements Gate {
        @Override
        public boolean test(Viewer viewer) {
            return true;
        }
    }

    record Unreadable(String line) implements Gate {
        @Override
        public boolean test(Viewer viewer) {
            return false;
        }
    }

    record Permission(String node) implements Gate {
        @Override
        public boolean test(Viewer viewer) {
            return viewer.hasPermission(node);
        }
    }

    record World(String name) implements Gate {
        @Override
        public boolean test(Viewer viewer) {
            return viewer.world().equalsIgnoreCase(name);
        }
    }

    record GameMode(String mode) implements Gate {
        @Override
        public boolean test(Viewer viewer) {
            return viewer.gameMode().equalsIgnoreCase(mode);
        }
    }

    record Not(Gate gate) implements Gate {
        @Override
        public boolean test(Viewer viewer) {
            return !gate.test(viewer);
        }
    }

    record All(List<Gate> gates) implements Gate {

        public All {
            gates = List.copyOf(gates);
        }

        @Override
        public boolean test(Viewer viewer) {
            return gates.stream().allMatch(gate -> gate.test(viewer));
        }
    }

    record Any(List<Gate> gates) implements Gate {

        public Any {
            gates = List.copyOf(gates);
        }

        @Override
        public boolean test(Viewer viewer) {
            return gates.stream().anyMatch(gate -> gate.test(viewer));
        }
    }

    record Compare(String left, Op op, String right) implements Gate {

        static final Pattern SHAPE = Pattern.compile("(.+?)\\s*(>=|<=|==|!=|>|<)\\s*(.+)");

        enum Op {
            AT_LEAST(">="),
            AT_MOST("<="),
            EQUAL("=="),
            NOT_EQUAL("!="),
            ABOVE(">"),
            BELOW("<");

            private final String written;

            Op(String written) {
                this.written = written;
            }

            static Op of(String written) {
                for (Op op : values()) {
                    if (op.written.equals(written)) {
                        return op;
                    }
                }
                throw new IllegalArgumentException("not a comparison: " + written);
            }
        }

        @Override
        public boolean test(Viewer viewer) {
            String have = viewer.placeholders(left).strip();
            String want = viewer.placeholders(right).strip();
            BigDecimal a = number(have);
            BigDecimal b = number(want);
            if (a != null && b != null) {
                int order = a.compareTo(b);
                return switch (op) {
                    case AT_LEAST -> order >= 0;
                    case AT_MOST -> order <= 0;
                    case EQUAL -> order == 0;
                    case NOT_EQUAL -> order != 0;
                    case ABOVE -> order > 0;
                    case BELOW -> order < 0;
                };
            }
            return switch (op) {
                case EQUAL -> have.equalsIgnoreCase(want);
                case NOT_EQUAL -> !have.equalsIgnoreCase(want);
                default -> false;
            };
        }

        private static @org.jspecify.annotations.Nullable BigDecimal number(String text) {
            try {
                return new BigDecimal(text.replace(",", ""));
            } catch (NumberFormatException notANumber) {
                return null;
            }
        }
    }
}
