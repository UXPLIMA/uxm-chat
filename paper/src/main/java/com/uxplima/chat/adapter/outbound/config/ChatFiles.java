package com.uxplima.chat.adapter.outbound.config;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import com.uxplima.uxmlib.config.HoconConfig;
import org.spongepowered.configurate.ConfigurationNode;

public final class ChatFiles {

    public static final String CHANNELS = "channels.conf";
    public static final String FORMATS = "formats.conf";
    public static final String CURRENCIES = "currencies.conf";
    public static final String FILTERS = "modules/filters/filters.conf";
    public static final String FILTER_WORDS = "modules/filters/words";

    public static final String EMOJIS = "modules/emojis/emojis.conf";
    public static final String TAGS = "modules/tags/tags.conf";
    public static final String COLOURS = "modules/colours/colours.conf";
    public static final String COLOURS_IMPORTED = "modules/colours/colours-imported.conf";
    public static final String ANNOUNCEMENTS = "modules/announcements/announcements.conf";
    public static final String EVENTS = "modules/events/events.conf";
    public static final String CUSTOM_COMMANDS = "modules/custom-commands/custom-commands.conf";
    public static final String GAMES = "modules/games/games.conf";
    public static final String GAME_WORDS = "modules/games/words";
    public static final String TRIVIA = "modules/games/trivia";

    public static final List<String> SHIPPED = List.of(
            CHANNELS,
            FORMATS,
            CURRENCIES,
            FILTERS,
            FILTER_WORDS + "/en.txt",
            FILTER_WORDS + "/tr.txt",
            FILTER_WORDS + "/de.txt",
            FILTER_WORDS + "/es.txt",
            FILTER_WORDS + "/fr.txt",
            FILTER_WORDS + "/pt.txt",
            FILTER_WORDS + "/ru.txt",
            EMOJIS,
            TAGS,
            COLOURS,
            ANNOUNCEMENTS,
            EVENTS,
            CUSTOM_COMMANDS,
            GAMES,
            GAME_WORDS + "/en.txt",
            GAME_WORDS + "/tr.txt",
            GAME_WORDS + "/de.txt",
            GAME_WORDS + "/es.txt",
            GAME_WORDS + "/fr.txt",
            GAME_WORDS + "/pt.txt",
            GAME_WORDS + "/ru.txt",
            TRIVIA + "/en.conf",
            TRIVIA + "/tr.conf",
            TRIVIA + "/de.conf",
            TRIVIA + "/es.conf",
            TRIVIA + "/fr.conf",
            TRIVIA + "/pt.conf",
            TRIVIA + "/ru.conf");

    private static final Map<String, String> FLAT = flat();
    private static final Pattern OLD_WORD_FILE = Pattern.compile("\"words_([A-Za-z_-]+)\\.txt\"");

    private ChatFiles() {}

    private static Map<String, String> flat() {
        Map<String, String> moves = new LinkedHashMap<>();
        moves.put("filters.conf", FILTERS);
        moves.put("emojis.conf", EMOJIS);
        moves.put("tags.conf", TAGS);
        moves.put("colours.conf", COLOURS);
        moves.put("colours-imported.conf", COLOURS_IMPORTED);
        moves.put("announcements.conf", ANNOUNCEMENTS);
        moves.put("events.conf", EVENTS);
        moves.put("custom-commands.conf", CUSTOM_COMMANDS);
        moves.put("games.conf", GAMES);
        return moves;
    }

    public static List<String> moveFlatLayout(Path folder) {
        Objects.requireNonNull(folder, "folder");
        List<String> notes = new ArrayList<>();
        FLAT.forEach((old, now) -> move(folder, old, now, notes));
        try (Stream<Path> files = Files.list(folder)) {
            for (Path file : files.toList()) {
                Matcher name = Pattern.compile("words_([A-Za-z_-]+)\\.txt")
                        .matcher(file.getFileName().toString());
                if (name.matches()) {
                    move(folder, file.getFileName().toString(), FILTER_WORDS + "/" + name.group(1) + ".txt", notes);
                }
            }
        } catch (IOException unreadable) {
            notes.add("cannot list " + folder + ": " + unreadable.getMessage());
        }
        pointFiltersAtWordFolder(folder.resolve(FILTERS), notes);
        splitGames(folder, notes);
        return List.copyOf(notes);
    }

    private static void move(Path folder, String old, String now, List<String> notes) {
        Path from = folder.resolve(old);
        Path to = folder.resolve(now);
        if (!Files.isRegularFile(from)) {
            return;
        }
        if (Files.exists(to)) {
            notes.add(old + " is left in place: " + now + " is there already");
            return;
        }
        try {
            Files.createDirectories(Objects.requireNonNull(to.getParent(), "parent"));
            Files.move(from, to, StandardCopyOption.ATOMIC_MOVE);
            notes.add("moved " + old + " to " + now);
        } catch (IOException failed) {
            notes.add("cannot move " + old + " to " + now + ": " + failed.getMessage());
        }
    }

    private static void pointFiltersAtWordFolder(Path filters, List<String> notes) {
        if (!Files.isRegularFile(filters)) {
            return;
        }
        try {
            String text = Files.readString(filters, StandardCharsets.UTF_8);
            String pointed = OLD_WORD_FILE.matcher(text).replaceAll("\"words/$1.txt\"");
            if (!pointed.equals(text)) {
                Files.writeString(filters, pointed, StandardCharsets.UTF_8);
                notes.add("pointed " + FILTERS + " at the lists in " + FILTER_WORDS);
            }
        } catch (IOException failed) {
            notes.add("cannot update " + FILTERS + ": " + failed.getMessage());
        }
    }

    private static void splitGames(Path folder, List<String> notes) {
        Path games = folder.resolve(GAMES);
        if (!Files.isRegularFile(games)) {
            return;
        }
        HoconConfig config = HoconConfig.load(games);
        ConfigurationNode words = config.nodeAt("words");
        ConfigurationNode trivia = config.nodeAt("trivia");
        if (words.virtual() && trivia.virtual()) {
            return;
        }
        try {
            Files.copy(games, games.resolveSibling("games.conf.bak"), StandardCopyOption.REPLACE_EXISTING);
            for (Map.Entry<Object, ? extends ConfigurationNode> language :
                    words.childrenMap().entrySet()) {
                String tag = String.valueOf(language.getKey()).toLowerCase(Locale.ROOT);
                List<String> list = Nodes.texts(words, String.valueOf(language.getKey()));
                writeOnce(folder.resolve(GAME_WORDS + "/" + tag + ".txt"), wordFile(list), notes);
            }
            Map<String, StringBuilder> banks = new LinkedHashMap<>();
            int index = 0;
            for (ConfigurationNode question : trivia.childrenList()) {
                index++;
                List<String> answers = Nodes.texts(question, "answers");
                for (Map.Entry<Object, ? extends ConfigurationNode> asked :
                        question.node("questions").childrenMap().entrySet()) {
                    String tag = String.valueOf(asked.getKey()).toLowerCase(Locale.ROOT);
                    banks.computeIfAbsent(tag, key -> new StringBuilder())
                            .append("q")
                            .append(index)
                            .append(" {\n  question = ")
                            .append(quoted(asked.getValue().getString("")))
                            .append("\n  answers = [ ")
                            .append(String.join(
                                    ", ",
                                    answers.stream().map(ChatFiles::quoted).toList()))
                            .append(" ]\n}\n\n");
                }
            }
            for (Map.Entry<String, StringBuilder> bank : banks.entrySet()) {
                writeOnce(
                        folder.resolve(TRIVIA + "/" + bank.getKey() + ".conf"),
                        bank.getValue().toString(),
                        notes);
            }
            words.raw(null);
            trivia.raw(null);
            config.save();
            notes.add("moved the words and trivia of " + GAMES + " into " + GAME_WORDS + " and " + TRIVIA
                    + "; the file as it was is games.conf.bak");
        } catch (IOException failed) {
            notes.add("cannot split " + GAMES + ": " + failed.getMessage());
        }
    }

    private static String wordFile(List<String> words) {
        return String.join("\n", words) + "\n";
    }

    private static void writeOnce(Path file, String text, List<String> notes) throws IOException {
        if (Files.exists(file)) {
            notes.add(file.getFileName() + " is there already; the copy in games.conf.bak is not written over it");
            return;
        }
        Files.createDirectories(Objects.requireNonNull(file.getParent(), "parent"));
        Files.writeString(file, text, StandardCharsets.UTF_8);
    }

    private static String quoted(String text) {
        return "\"" + text.replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
    }

    public static List<String> wordFiles(Path folder) {
        if (!Files.isDirectory(folder)) {
            return List.of();
        }
        try (Stream<Path> files = Files.list(folder)) {
            return files.map(file -> file.getFileName().toString())
                    .filter(name -> name.endsWith(".txt"))
                    .sorted()
                    .toList();
        } catch (IOException unreadable) {
            return List.of();
        }
    }
}
