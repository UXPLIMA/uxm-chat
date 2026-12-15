package com.uxplima.chat.adapter.outbound.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;

import com.uxplima.chat.domain.game.GameKind;
import com.uxplima.chat.domain.game.Round;
import com.uxplima.uxmlib.config.HoconConfig;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ChatFilesTest {

    private static final String OLD_GAMES = """
            every-seconds = 120
            words {
              en = [ "diamond" ]
              tr = [ "elmas" ]
            }
            trivia = [
              {
                questions { en = "What do you need to enter the End?", tr = "End'e girmek için ne gerekir?" }
                answers = [ "eye of ender", "ender gözü" ]
              }
            ]
            """;

    private static final String OLD_FILTERS = """
            filters {
              swear {
                action = "censor"
                words = []
                word-files = [ "words_en.txt", "words_tr.txt" ]
              }
            }
            """;

    @TempDir
    Path folder;

    private void write(String name, String text) throws IOException {
        Path file = folder.resolve(name);
        Files.createDirectories(java.util.Objects.requireNonNull(file.getParent(), "parent"));
        Files.writeString(file, text);
    }

    @Test
    void theFilesOfAFlatFolderMoveIntoTheirModuleFolders() throws IOException {
        write("tags.conf", "# my own tags\ntags {}\n");
        write("announcements.conf", "bundles {}\n");
        write("words_en.txt", "badword\n");
        write("words_tr.txt", "kötükelime\n");
        write("filters.conf", OLD_FILTERS);
        write("channels.conf", "channels {}\n");

        List<String> notes = ChatFiles.moveFlatLayout(folder);

        assertThat(folder.resolve(ChatFiles.TAGS)).hasContent("# my own tags\ntags {}");
        assertThat(folder.resolve(ChatFiles.ANNOUNCEMENTS)).exists();
        assertThat(folder.resolve(ChatFiles.FILTER_WORDS + "/en.txt")).hasContent("badword");
        assertThat(folder.resolve(ChatFiles.FILTER_WORDS + "/tr.txt")).hasContent("kötükelime");
        assertThat(folder.resolve("tags.conf")).doesNotExist();
        assertThat(folder.resolve("words_en.txt")).doesNotExist();
        assertThat(folder.resolve("channels.conf"))
                .as("a root file stays in the root")
                .exists();
        assertThat(Files.readString(folder.resolve(ChatFiles.FILTERS)))
                .contains("\"words/en.txt\", \"words/tr.txt\"")
                .doesNotContain("words_");
        assertThat(notes).contains("moved tags.conf to " + ChatFiles.TAGS);
    }

    @Test
    void theMovedWordListsStillCatchTheirWords() throws IOException {
        write("words_tr.txt", "kötükelime\n");
        write("filters.conf", OLD_FILTERS);
        ChatFiles.moveFlatLayout(folder);
        Path filters = folder.resolve("modules/filters");
        List<String> read = new java.util.ArrayList<>();

        FiltersFile.read(
                HoconConfig.load(folder.resolve(ChatFiles.FILTERS)),
                name -> {
                    read.add(name);
                    try {
                        Path list = filters.resolve(name);
                        return Files.isRegularFile(list) ? Files.readAllLines(list) : List.of();
                    } catch (IOException unreadable) {
                        throw new java.io.UncheckedIOException(unreadable);
                    }
                },
                ChatFiles.wordFiles(folder.resolve(ChatFiles.FILTER_WORDS)).stream()
                        .map(file -> "words/" + file)
                        .toList());

        assertThat(read).containsOnlyOnce("words/tr.txt");
    }

    @Test
    void theWordsAndTriviaOfAnOldGamesFileGoIntoTheirLanguageFiles() throws IOException {
        write("games.conf", OLD_GAMES);

        ChatFiles.moveFlatLayout(folder);

        assertThat(folder.resolve(ChatFiles.GAME_WORDS + "/en.txt")).content().contains("diamond");
        assertThat(folder.resolve(ChatFiles.GAME_WORDS + "/tr.txt")).content().contains("elmas");
        assertThat(folder.resolve("modules/games/games.conf.bak")).content().contains("trivia");
        HoconConfig games = HoconConfig.load(folder.resolve(ChatFiles.GAMES));
        assertThat(games.nodeAt("words").virtual()).isTrue();
        assertThat(games.nodeAt("trivia").virtual()).isTrue();
        assertThat(games.getInt("every-seconds", 0))
                .as("the operator's settings stay")
                .isEqualTo(120);

        GamesFile.Read read = GamesFile.read(games, folder);
        Round trivia = read.maker().make(GameKind.TRIVIA, Instant.EPOCH, false);
        assertThat(read.problems()).isEmpty();
        assertThat(trivia.prompt("tr")).isEqualTo("End'e girmek için ne gerekir?");
        assertThat(trivia.prompt("en")).isEqualTo("What do you need to enter the End?");
        assertThat(trivia.answeredBy("ender gözü")).isTrue();
        assertThat(trivia.answeredBy("eye of ender")).isTrue();
    }

    @Test
    void aQuestionInTwoLanguageFilesIsOneQuestionThatTakesEitherAnswer() throws IOException {
        write(
                ChatFiles.TRIVIA + "/en.conf",
                "creeper { question = \"Which mob explodes?\", answers = [ \"creeper\" ] }\n");
        write(
                ChatFiles.TRIVIA + "/tr.conf",
                "creeper { question = \"Hangi yaratık patlar?\", answers = [ \"kriper\" ] }\n");
        write(ChatFiles.GAMES, "every-seconds = 300\n");

        GamesFile.Read read = GamesFile.read(HoconConfig.load(folder.resolve(ChatFiles.GAMES)), folder);
        Round round = read.maker().make(GameKind.TRIVIA, Instant.EPOCH, false);

        assertThat(round.prompt("tr")).isEqualTo("Hangi yaratık patlar?");
        assertThat(round.answeredBy("kriper")).isTrue();
        assertThat(round.answeredBy("creeper")).isTrue();
    }

    @Test
    void aFileWhoseNewPlaceIsTakenStaysWhereItIs() throws IOException {
        write("emojis.conf", "old\n");
        write(ChatFiles.EMOJIS, "new\n");

        List<String> notes = ChatFiles.moveFlatLayout(folder);

        assertThat(folder.resolve("emojis.conf")).hasContent("old");
        assertThat(folder.resolve(ChatFiles.EMOJIS)).hasContent("new");
        assertThat(notes).contains("emojis.conf is left in place: " + ChatFiles.EMOJIS + " is there already");
    }

    @Test
    void aFolderThatHasMovedMovesNothingAgain() throws IOException {
        write("games.conf", OLD_GAMES);
        write("filters.conf", OLD_FILTERS);
        ChatFiles.moveFlatLayout(folder);

        assertThat(ChatFiles.moveFlatLayout(folder)).isEmpty();
    }
}
