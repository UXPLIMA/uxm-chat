package com.uxplima.chat.application.chat;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Locale;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import net.kyori.adventure.text.Component;

import org.junit.jupiter.api.Test;

class DrawingsTest {

    private static Drawings.Drawn drawn(String text) {
        return new Drawings.Drawn(Component.text(text), Component.text(text));
    }

    @Test
    void aLineFromAnotherServerReadsInTheReadersLanguageOrFallsBackToTheConsoleDrawing() {
        Drawings received = Drawings.received(drawn("[VIP] Alex"), Map.of("tr", drawn("[ÖZEL] Alex")));

        assertThat(received.in(Locale.forLanguageTag("tr-TR")).java())
                .as("a reader with a region reads their language")
                .isEqualTo(Component.text("[ÖZEL] Alex"));
        assertThat(received.in(Locale.GERMAN).java())
                .as("a language the other server did not draw falls back")
                .isEqualTo(Component.text("[VIP] Alex"));
    }

    @Test
    void eachLanguageIsDrawnOnceHoweverManyReadersReadIt() {
        AtomicInteger draws = new AtomicInteger();
        Drawings line = Drawings.perLanguage(Locale.ENGLISH, locale -> {
            draws.incrementAndGet();
            return drawn(locale.getLanguage());
        });

        for (int reader = 0; reader < 50; reader++) {
            line.in(reader % 2 == 0 ? Locale.ENGLISH : Locale.forLanguageTag("tr"));
        }

        assertThat(draws).hasValue(2);
        assertThat(line.fallback().java()).isEqualTo(Component.text("en"));
    }
}
