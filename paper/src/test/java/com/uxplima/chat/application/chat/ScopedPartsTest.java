package com.uxplima.chat.application.chat;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;

import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;

class ScopedPartsTest {

    private static @Nullable TextColor colourOf(Component line, String text) {
        if (line instanceof TextComponent plain && plain.content().equals(text)) {
            return plain.color();
        }
        for (Component child : line.children()) {
            if (PlainTextComponentSerializer.plainText().serialize(child).contains(text)) {
                TextColor found = colourOf(child, text);
                return found != null ? found : child.color();
            }
        }
        return null;
    }

    @Test
    void aTagThatLeavesItsColourOpenDoesNotColourTheNameAfterIt() {
        String source = LineRenderer.scoped("<#B8BED6>[Player] ") + LineRenderer.scoped("Alex");

        Component line = LineRenderer.draw(source, List.of(), LineRenderer.JAVA);

        assertThat(PlainTextComponentSerializer.plainText().serialize(line)).isEqualTo("[Player] Alex");
        assertThat(colourOf(line, "[Player] ")).isEqualTo(TextColor.fromHexString("#B8BED6"));
        assertThat(colourOf(line, "Alex"))
                .as("the name keeps the reader's default colour")
                .isNull();
    }

    @Test
    void aColourTheOperatorClosesIsDrawnAsBefore() {
        String source = LineRenderer.scoped("<red>[Admin]</red> ") + LineRenderer.scoped("<white>Alex");

        Component line = LineRenderer.draw(source, List.of(), LineRenderer.JAVA);

        assertThat(colourOf(line, "Alex")).isEqualTo(TextColor.color(0xFFFFFF));
    }
}
