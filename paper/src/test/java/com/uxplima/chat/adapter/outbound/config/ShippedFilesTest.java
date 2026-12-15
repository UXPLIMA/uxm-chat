package com.uxplima.chat.adapter.outbound.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;

import com.uxplima.chat.domain.channel.Channel;
import com.uxplima.chat.domain.format.FormatBook;
import com.uxplima.chat.domain.game.GameKind;
import com.uxplima.uxmlib.config.HoconConfig;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ShippedFilesTest {

    @TempDir
    Path folder;

    private HoconConfig shipped(String name) throws IOException {
        return HoconConfig.load(copied(name));
    }

    private Path copied(String name) throws IOException {
        Path file = folder.resolve(name);
        Files.createDirectories(Objects.requireNonNull(file.getParent(), "parent"));
        try (InputStream in = Objects.requireNonNull(getClass().getResourceAsStream("/" + name), name)) {
            Files.copy(in, file, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        }
        return file;
    }

    private HoconConfig written(String text) throws IOException {
        Path file = Files.createTempFile(folder, "written", ".conf");
        Files.writeString(file, text);
        return HoconConfig.load(file);
    }

    @Test
    void theShippedChannelsAllHaveTheFormatTheyName() throws IOException {
        List<Channel> channels = ChannelsFile.read(shipped("channels.conf"));
        FormatBook formats = FormatsFile.read(shipped("formats.conf"));

        assertThat(channels)
                .extracting(channel -> channel.id().value())
                .containsExactlyInAnyOrder("global", "local", "world", "trade", "help", "staff");
        for (Channel channel : channels) {
            assertThat(formats.pick(channel, List.of()).name())
                    .isEqualTo(channel.id().value());
        }
    }

    @Test
    void theMostSpecificFormatWins() throws IOException {
        FormatBook formats = FormatsFile.read(written("""
                default = "plain"
                group-order = [ "admin", "vip" ]
                group-formats { vip = "gold" }
                formats {
                  plain { parts = [ { name = "message", template = "<message>" } ] }
                  gold  { parts = [ { name = "message", template = "<gold><message>" } ] }
                  trade { parts = [ { name = "message", template = "$ <message>" } ] }
                  admin-trade { parts = [ { name = "message", template = "! <message>" } ] }
                }
                """));
        List<Channel> channels = ChannelsFile.read(written("""
                channels {
                  global { kind = "global" }
                  trade { kind = "global", format = "trade", group-formats { admin = "admin-trade" } }
                }
                """));
        Channel global = channels.stream()
                .filter(c -> c.id().value().equals("global"))
                .findFirst()
                .orElseThrow();
        Channel trade = channels.stream()
                .filter(c -> c.id().value().equals("trade"))
                .findFirst()
                .orElseThrow();

        assertThat(formats.pick(trade, List.of("admin", "vip")).name()).isEqualTo("admin-trade");
        assertThat(formats.pick(trade, List.of("vip")).name()).isEqualTo("trade");
        assertThat(formats.pick(global, List.of("vip")).name()).isEqualTo("gold");
        assertThat(formats.pick(global, List.of("member")).name()).isEqualTo("plain");
    }

    @Test
    void theShippedFiltersTagsColoursAndGamesReadWithoutProblems() throws IOException {
        for (String content : ChatFiles.SHIPPED) {
            copied(content);
        }
        FiltersFile.Read filters = FiltersFile.read(
                shipped(ChatFiles.FILTERS),
                name -> List.of("badword"),
                ChatFiles.wordFiles(folder.resolve(ChatFiles.FILTER_WORDS)).stream()
                        .map(file -> "words/" + file)
                        .toList());
        assertThat(filters.problems()).isEmpty();
        assertThat(TagsFile.read(shipped(ChatFiles.TAGS)).problems()).isEmpty();
        assertThat(TagsFile.read(shipped(ChatFiles.TAGS)).parts().seed()).hasSize(7);
        assertThat(ColoursFile.read(shipped(ChatFiles.COLOURS)).problems()).isEmpty();
        GamesFile.Read games = GamesFile.read(shipped(ChatFiles.GAMES), folder);
        assertThat(games.problems()).isEmpty();
        assertThat(games.maker().can(GameKind.TRIVIA)).isTrue();
        assertThat(games.maker().can(GameKind.UNSCRAMBLE)).isTrue();
        assertThat(AnnouncementsFile.read(shipped(ChatFiles.ANNOUNCEMENTS)).problems())
                .isEmpty();
        assertThat(CustomCommandsFile.read(shipped(ChatFiles.CUSTOM_COMMANDS)).problems())
                .isEmpty();
    }

    @Test
    void everyLineTheShippedContentNamesWithAnAtIsInEveryLanguage() throws IOException {
        List<String> files = new java.util.ArrayList<>(ChatFiles.SHIPPED);
        files.add("config.conf");
        java.util.regex.Pattern named = java.util.regex.Pattern.compile("\"@([a-z0-9-]+(?:\\.[a-z0-9-]+)+)\"");
        java.util.Set<String> keys = new java.util.TreeSet<>();
        for (String content : files) {
            try (InputStream in = Objects.requireNonNull(getClass().getResourceAsStream("/" + content), content)) {
                java.util.regex.Matcher found =
                        named.matcher(new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8));
                while (found.find()) {
                    keys.add(found.group(1));
                }
            }
        }
        assertThat(keys)
                .contains("channel-name.global", "announce.discord", "tag-category.general", "colour-name.cherry");
        for (String language : List.of("en", "tr", "de", "es", "fr", "pt", "ru")) {
            HoconConfig messages = shipped("messages/messages_" + language + ".conf");
            assertThat(keys)
                    .as("lines missing from messages_" + language)
                    .allSatisfy(key -> assertThat(
                                    messages.nodeAt((Object[]) key.split("\\.")).virtual())
                            .as(key)
                            .isFalse());
        }
    }
}
