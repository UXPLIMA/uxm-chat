package com.uxplima.chat.application.chat;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;

class HistoryTest {

    private static final UUID ALEX = UUID.fromString("00000000-0000-0000-0000-00000000000a");
    private static final UUID SAM = UUID.fromString("00000000-0000-0000-0000-00000000000b");
    private static final Instant NOW = Instant.parse("2026-10-29T12:00:00Z");

    @Test
    void aSpeakersOwnLinesComeNewestFirstAndOthersLeaveThemOut() {
        History history = new History();
        history.add(ALEX, "one", NOW);
        history.add(SAM, "hi", NOW);
        history.add(ALEX, "two", NOW.plusSeconds(1));

        assertThat(history.ownTexts(ALEX)).containsExactly("two", "one");
        assertThat(history.ownTimes(ALEX)).containsExactly(NOW.plusSeconds(1), NOW);
        assertThat(history.othersTexts(ALEX)).containsExactly("hi");
        assertThat(history.othersTexts(SAM)).containsExactly("two", "one");
    }

    @Test
    void manySpeakersAtOnceKeepTheBoundAndLoseNoLineOfTheLastTen() throws InterruptedException {
        History history = new History();
        List<Thread> speakers = new ArrayList<>();
        for (int speaker = 0; speaker < 8; speaker++) {
            UUID id = new UUID(0, speaker);
            speakers.add(Thread.ofVirtual().start(() -> {
                for (int line = 0; line < 200; line++) {
                    history.add(id, Integer.toString(line), NOW);
                }
            }));
        }
        for (Thread speaker : speakers) {
            speaker.join();
        }

        for (int speaker = 0; speaker < 8; speaker++) {
            assertThat(history.ownTexts(new UUID(0, speaker)))
                    .containsExactly("199", "198", "197", "196", "195", "194", "193", "192", "191", "190");
        }
        assertThat(history.othersTexts(ALEX)).hasSize(30);
    }
}
