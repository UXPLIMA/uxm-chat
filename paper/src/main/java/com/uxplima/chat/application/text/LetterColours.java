package com.uxplima.chat.application.text;

import java.util.List;
import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.minimessage.Context;
import net.kyori.adventure.text.minimessage.tag.Modifying;
import net.kyori.adventure.text.minimessage.tag.Tag;
import net.kyori.adventure.text.minimessage.tag.resolver.ArgumentQueue;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

public final class LetterColours {

    public static final String NAME = "letters";

    private LetterColours() {}

    public static TagResolver resolver() {
        return TagResolver.resolver(NAME, LetterColours::create);
    }

    private static Tag create(ArgumentQueue arguments, Context context) {
        String mode = arguments.popOr("letters needs a mode").value().toLowerCase(Locale.ROOT);
        java.util.ArrayList<TextColor> colours = new java.util.ArrayList<>();
        while (arguments.hasNext()) {
            String written = arguments.pop().value();
            TextColor colour = written.startsWith("#")
                    ? TextColor.fromHexString(written)
                    : NamedTextColor.NAMES.value(written.toLowerCase(Locale.ROOT));
            if (colour != null) {
                colours.add(colour);
            }
        }
        if (colours.isEmpty()) {
            throw context.newException("letters needs at least one #rrggbb colour", arguments);
        }
        return new Painter(List.copyOf(colours), mode.equals("random"));
    }

    private static final class Painter implements Modifying {

        private final List<TextColor> colours;
        private final boolean random;
        private int next;

        Painter(List<TextColor> colours, boolean random) {
            this.colours = colours;
            this.random = random;
        }

        @Override
        public Component apply(Component current, int depth) {
            if (current.style().color() != null && depth > 0) {
                return current.children(List.of());
            }
            if (!(current instanceof TextComponent text) || text.content().isEmpty()) {
                return Component.empty().mergeStyle(current);
            }
            TextComponent.Builder painted = Component.text();
            text.content().codePoints().forEach(point -> {
                String letter = new String(Character.toChars(point));
                if (Character.isWhitespace(point)) {
                    painted.append(Component.text(letter, current.style()));
                    return;
                }
                painted.append(Component.text(letter, current.style().color(pick())));
            });
            return painted.build();
        }

        private TextColor pick() {
            if (random) {
                return colours.get(ThreadLocalRandom.current().nextInt(colours.size()));
            }
            TextColor colour = colours.get(next % colours.size());
            next++;
            return colour;
        }
    }
}
