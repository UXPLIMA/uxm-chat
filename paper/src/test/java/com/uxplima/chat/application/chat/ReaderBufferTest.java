package com.uxplima.chat.application.chat;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.kyori.adventure.text.Component;

import com.uxplima.chat.domain.line.LineId;
import org.junit.jupiter.api.Test;

class ReaderBufferTest {

    private static final UUID ALEX = UUID.fromString("00000000-0000-0000-0000-00000000000a");
    private static final UUID SAM = UUID.fromString("00000000-0000-0000-0000-00000000000b");

    private static ReaderBuffer.Entry line(LineId id, String text) {
        return new ReaderBuffer.Entry(id, SAM, "Sam", text, Component.text(text));
    }

    @Test
    void aTakenBackLineLeavesThePrivateMessagesAndNoticesAroundIt() {
        ReaderBuffer buffer = new ReaderBuffer();
        LineId kept = LineId.random();
        LineId taken = LineId.random();
        buffer.add(ALEX, line(kept, "hello"));
        buffer.addOwn(ALEX, Component.text("[Sam -> me] psst"));
        buffer.add(ALEX, line(taken, "rude"));
        buffer.addOwn(ALEX, Component.text("You have 1 unread letter."));

        ReaderBuffer.Removal redrawn =
                buffer.remove(taken).getOrDefault(ALEX, new ReaderBuffer.Removal(List.of(), List.of()));

        assertThat(redrawn.gone()).containsExactly(Component.text("rude"));
        assertThat(redrawn.left())
                .containsExactly(
                        Component.text("hello"),
                        Component.text("[Sam -> me] psst"),
                        Component.text("You have 1 unread letter."));
    }

    @Test
    void aReaderWhoNeverGotTheLineIsNotDrawnAgain() {
        ReaderBuffer buffer = new ReaderBuffer();
        LineId taken = LineId.random();
        buffer.add(ALEX, line(taken, "rude"));
        buffer.addOwn(SAM, Component.text("[Alex -> me] hi"));

        assertThat(buffer.remove(taken)).containsOnlyKeys(ALEX);
    }

    @Test
    void aRunOfNoticesNeverPushesOutAChatLineStillOnScreen() {
        ReaderBuffer buffer = new ReaderBuffer();
        LineId early = LineId.random();
        buffer.add(ALEX, line(early, "early"));
        for (int notice = 0; notice < 500; notice++) {
            buffer.addOwn(ALEX, Component.text("notice " + notice));
        }

        assertThat(buffer.find(ALEX, early)).isPresent();
        assertThat(buffer.remove(early)
                        .getOrDefault(ALEX, new ReaderBuffer.Removal(List.of(), List.of()))
                        .left())
                .hasSize(50)
                .endsWith(Component.text("notice 499"));
    }

    @Test
    void readersWrittenToAtOnceKeepEveryLineUpToTheirShare() throws InterruptedException {
        ReaderBuffer buffer = new ReaderBuffer();
        List<Thread> writers = new ArrayList<>();
        for (int writer = 0; writer < 4; writer++) {
            writers.add(Thread.ofVirtual().start(() -> {
                for (int at = 0; at < 30; at++) {
                    buffer.add(ALEX, line(LineId.random(), "chat"));
                    buffer.addOwn(ALEX, Component.text("notice"));
                }
            }));
        }
        for (Thread writer : writers) {
            writer.join();
        }

        List<Component> kept = buffer.all(ALEX);
        assertThat(kept.stream().filter(Component.text("chat")::equals)).hasSize(100);
        assertThat(kept.stream().filter(Component.text("notice")::equals)).hasSize(50);
    }
}
