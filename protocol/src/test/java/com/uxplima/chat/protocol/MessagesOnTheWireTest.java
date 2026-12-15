package com.uxplima.chat.protocol;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.Test;

class MessagesOnTheWireTest {

    private static final UUID ALEX = UUID.fromString("00000000-0000-0000-0000-00000000000a");

    @Test
    void aRouteArrivesAsItWasSentAndKnowsWhichServerDecidesIt() {
        RouteMessage quit = new RouteMessage(RouteMessage.QUIT, ALEX, "Alex", "lobby", "", "", "");
        RouteMessage said = quit.said("<gold>Alex", "@events.quit");

        assertThat(RouteMessage.decode(said.encode())).isEqualTo(said);
        assertThat(quit.deciding()).isEqualTo("lobby");
        assertThat(new RouteMessage(RouteMessage.SWITCH, ALEX, "Alex", "lobby", "survival", "", "").deciding())
                .isEqualTo("survival");
    }

    @Test
    void aPrivateMessageAndItsAnswerArriveAsTheyWereSent() {
        PrivateMessage message =
                new PrivateMessage(UUID.randomUUID(), ALEX, "Alex", "<gold>Alex", "Sam", "hi", "<red>hi", false);
        PrivateAnswer answer = new PrivateAnswer(message.id(), ALEX, "Sam", "away", "back at six");

        assertThat(PrivateMessage.decode(message.encode())).isEqualTo(message);
        assertThat(PrivateAnswer.decode(answer.encode())).isEqualTo(answer);
    }

    @Test
    void aLineArrivesWithItsDrawingInEveryLanguage() {
        LineMessage line = new LineMessage(
                UUID.randomUUID(),
                ALEX,
                "Alex",
                "global",
                "{\"text\":\"[VIP] Alex: hi\"}",
                "{\"text\":\"[VIP] Alex: hi\"}",
                "hi",
                List.of(),
                false,
                false,
                1L,
                Map.of(
                        "en", new LineMessage.Drawing("{\"text\":\"[VIP] Alex: hi\"}", "{\"text\":\"[VIP] Alex: hi\"}"),
                        "tr",
                                new LineMessage.Drawing(
                                        "{\"text\":\"[ÖZEL] Alex: hi\"}", "{\"text\":\"[ÖZEL] Alex: hi\"}")));

        assertThat(LineMessage.decode(line.encode())).isEqualTo(line);
    }

    @Test
    void aLineFromAServerThatSendsNoLanguagesStillArrives() throws IOException {
        LineMessage line = new LineMessage(
                UUID.randomUUID(), ALEX, "Alex", "global", "{}", "{}", "hi", List.of(), false, false, 1L, Map.of());
        byte[] withLanguages = line.encode();
        byte[] older = Arrays.copyOf(withLanguages, withLanguages.length - Integer.BYTES);

        assertThat(LineMessage.decode(older)).isEqualTo(line);
    }

    @Test
    void presenceArrivesAsItWasSent() {
        PresenceMessage presence =
                new PresenceMessage("lobby", List.of(new PresenceMessage.Entry(ALEX, "Alex", true, false)));

        assertThat(PresenceMessage.decode(presence.encode())).isEqualTo(presence);
    }

    @Test
    void aPresenceThatClaimsTooManyPlayersIsRefusedBeforeAnythingIsBuilt() throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (DataOutputStream out = new DataOutputStream(bytes)) {
            out.writeUTF("lobby");
            out.writeInt(Integer.MAX_VALUE);
        }

        assertThatThrownBy(() -> PresenceMessage.decode(bytes.toByteArray())).isInstanceOf(RuntimeException.class);
    }
}
