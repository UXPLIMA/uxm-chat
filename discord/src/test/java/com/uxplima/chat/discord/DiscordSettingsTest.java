package com.uxplima.chat.discord;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Objects;

import com.uxplima.uxmlib.config.HoconConfig;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class DiscordSettingsTest {

    @TempDir
    Path folder;

    private DiscordSettings read(String text) throws IOException {
        Path file = folder.resolve("discord.conf");
        Files.writeString(file, text);
        return DiscordSettings.read(HoconConfig.load(file));
    }

    @Test
    void theShippedFileReadsAndPostsNothingUntilFilledIn() throws IOException {
        Path file = folder.resolve("shipped.conf");
        try (InputStream in = Objects.requireNonNull(getClass().getResourceAsStream("/discord.conf"))) {
            Files.copy(in, file);
        }
        DiscordSettings settings = DiscordSettings.read(HoconConfig.load(file));

        assertThat(settings.token()).isEmpty();
        assertThat(settings.events().isSet()).isFalse();
        assertThat(settings.eventKinds()).contains("JOIN", "DEATH", "NETWORK_JOIN");
        assertThat(settings.text("bot-line", Map.of("name", "Alex", "text", "hi")))
                .isEqualTo("**Alex**: hi");
    }

    @Test
    void aBridgeIsFoundFromEitherSide() throws IOException {
        DiscordSettings settings = read("""
                bridges = [
                  { channel = "global", discord-channel = "111", webhook = "https://discord.com/api/webhooks/1/x" }
                  { channel = "staff", discord-channel = "222", to-game = false }
                ]
                """);

        assertThat(settings.bridgeOf("GLOBAL")).hasValueSatisfying(bridge -> {
            assertThat(bridge.target().webhook()).startsWith("https://");
            assertThat(bridge.toGame()).isTrue();
        });
        assertThat(settings.bridgeForDiscord("222"))
                .hasValueSatisfying(bridge -> assertThat(bridge.toGame()).isFalse());
        assertThat(settings.bridgeForDiscord("333")).isEmpty();
    }

    @Test
    void aSecretWrittenAsAnEnvironmentVariableIsReadFromIt() throws IOException {
        String path = System.getenv("PATH");
        DiscordSettings settings = read("bot { token = \"env:PATH\" }\nbot.guild = \"1\"");

        assertThat(settings.token()).isEqualTo(Objects.requireNonNullElse(path, ""));
        assertThat(read("bot { token = \"env:UXMCHAT_NOT_SET_ANYWHERE\" }").token())
                .isEmpty();
    }
}
