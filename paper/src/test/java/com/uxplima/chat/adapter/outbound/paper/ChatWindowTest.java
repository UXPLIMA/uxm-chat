package com.uxplima.chat.adapter.outbound.paper;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import net.kyori.adventure.text.Component;

import org.junit.jupiter.api.Test;

class ChatWindowTest {

    private static final Component LINE = Component.text("Alex: buy cheap gold at example.net");

    private static ChatWindow.Message ours(String packet, Component content) {
        return new ChatWindow.Message(packet, content);
    }

    @Test
    void aRemovedLineLeavesTheWindowAndEveryOtherMessageIsSentAgainInOrder() {
        ChatWindow window = new ChatWindow();
        window.record(ours("crate reward", Component.text("You won a key")));
        window.record(ours("the line", LINE));
        window.record(new ChatWindow.Message("server notice", null));

        ChatWindow.Redraw redraw = window.without(List.of(LINE)).orElseThrow();

        assertThat(redraw.replay()).containsExactly("crate reward", "server notice");
        assertThat(redraw.blanks() + redraw.replay().size())
                .as("the redraw fills the client's whole history, so nothing older stays behind")
                .isEqualTo(ChatWindow.CLIENT_HISTORY);
        assertThat(window.size())
                .as("the redraw writes the window again as it goes out")
                .isZero();
    }

    @Test
    void aWindowKeepsWhatAClientKeepsAndOnlyTheNewestOfTwoEqualLinesLeaves() {
        ChatWindow window = new ChatWindow();
        window.record(ours("first copy", LINE));
        for (int message = 0; message < 120; message++) {
            window.record(ours("message " + message, Component.text(message)));
        }
        window.record(ours("second copy", LINE));

        ChatWindow.Redraw redraw = window.without(List.of(LINE)).orElseThrow();

        assertThat(redraw.replay()).hasSize(ChatWindow.CLIENT_HISTORY - 1).doesNotContain("second copy");
        assertThat(redraw.replay().getFirst()).isEqualTo("message 21");
        assertThat(redraw.blanks()).isEqualTo(1);
    }

    @Test
    void aLineThatAlreadyLeftTheWindowChangesNothing() {
        ChatWindow window = new ChatWindow();
        window.record(ours("crate reward", Component.text("You won a key")));

        assertThat(window.without(List.of(LINE))).isEmpty();
        assertThat(window.size()).isEqualTo(1);
    }
}
