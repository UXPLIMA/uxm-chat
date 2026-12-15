package com.uxplima.chat.adapter.outbound.legacy;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import com.uxplima.chat.adapter.outbound.config.ChatFiles;
import com.uxplima.chat.adapter.outbound.config.TagsFile;
import com.uxplima.chat.application.port.ColourStore;
import com.uxplima.chat.application.port.TagProfileStore;
import com.uxplima.chat.application.port.TagStore;
import com.uxplima.chat.domain.colour.ColourChoice;
import com.uxplima.chat.domain.tag.Tag;
import com.uxplima.chat.domain.tag.TagId;
import com.uxplima.chat.domain.tag.TagProfile;
import com.uxplima.chat.domain.tag.Worn;
import com.uxplima.uxmlib.config.HoconConfig;
import com.uxplima.uxmlib.storage.sql.Database;
import com.uxplima.uxmlib.storage.sql.StorageSettings;
import com.uxplima.uxmlib.text.message.CatalogLine;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.spongepowered.configurate.ConfigurationNode;

public final class LegacyImport {

    private static final Pattern GRADIENT = Pattern.compile("<gradient:([^>]+)>");
    private static final Pattern SOLID = Pattern.compile("<(#[0-9a-fA-F]{6}|[a-z_]{3,16})>");

    private final Path plugins;
    private final Path own;
    private final Logger logger;

    public LegacyImport(Path plugins, Path own, Logger logger) {
        this.plugins = Objects.requireNonNull(plugins, "plugins");
        this.own = Objects.requireNonNull(own, "own");
        this.logger = Objects.requireNonNull(logger, "logger");
    }

    public void tags(TagStore tags, TagProfileStore profiles, Set<String> only) {
        Path folder = plugins.resolve("uxmTags");
        Path marker = own.resolve(".imported-uxmtags");
        if (!Files.isDirectory(folder) || Files.exists(marker)) {
            return;
        }
        HoconConfig config = HoconConfig.load(folder.resolve("config.conf"));
        int count = 0;
        int position = 0;
        for (Map.Entry<Object, ? extends ConfigurationNode> entry :
                config.nodeAt("tags").childrenMap().entrySet()) {
            String id = String.valueOf(entry.getKey());
            if (!only.isEmpty() && !only.contains(id)) {
                continue;
            }
            try {
                Tag tag = TagsFile.tag(id, entry.getValue(), position++, "uxmtags.tag.");
                tags.save(tag);
                count++;
            } catch (IllegalArgumentException broken) {
                logger.warn("The uxm-tags tag {} is not imported: {}", id, broken.getMessage());
            }
        }
        int players = 0;
        StorageSettings storage = StorageSettings.read(config, "storage", "tags.db", "uxmtags_");
        try (Database old = storage.open(folder, "uxmTags")) {
            Map<UUID, String> worn = new java.util.HashMap<>();
            old.transaction(sql -> sql.query(
                            "SELECT player_id, tag_id FROM " + storage.table("worn"),
                            statement -> {},
                            row -> Map.entry(row.getString("player_id"), row.getString("tag_id"))))
                    .forEach(row -> worn.put(UUID.fromString(row.getKey()), row.getValue()));
            Map<UUID, List<String>> granted = new java.util.HashMap<>();
            old.transaction(sql -> sql.query(
                            "SELECT player_id, tag_id FROM " + storage.table("grant"),
                            statement -> {},
                            row -> Map.entry(row.getString("player_id"), row.getString("tag_id"))))
                    .forEach(row -> granted.computeIfAbsent(UUID.fromString(row.getKey()), key -> new ArrayList<>())
                            .add(row.getValue()));
            Set<UUID> everyone = new java.util.HashSet<>(worn.keySet());
            everyone.addAll(granted.keySet());
            for (UUID player : everyone) {
                TagProfile profile = profiles.profileOf(player);
                for (String id : granted.getOrDefault(player, List.of())) {
                    if (TagId.valid(id)) {
                        profile = profile.owning(TagId.of(id));
                    }
                }
                String wearing = worn.get(player);
                if (wearing != null && TagId.valid(wearing) && profile.worn().isEmpty()) {
                    profile = profile.wearing(Optional.of(new Worn(TagId.of(wearing), Optional.empty())));
                }
                profiles.saveProfile(player, profile);
                players++;
            }
        } catch (RuntimeException unreadable) {
            logger.warn("The uxm-tags database cannot be read; its players keep no tag: {}", unreadable.toString());
        }
        mark(marker);
        logger.info("Imported {} tags and the tags of {} players from uxm-tags", count, players);
    }

    public void tagWords(Path messages) {
        Path folder = plugins.resolve("uxmTags");
        Path marker = own.resolve(".imported-uxmtags-words");
        if (!Files.isDirectory(folder) || Files.exists(marker)) {
            return;
        }
        Set<String> keys = new LinkedHashSet<>();
        HoconConfig config = HoconConfig.load(folder.resolve("config.conf"));
        for (ConfigurationNode tag : config.nodeAt("tags").childrenMap().values()) {
            String display = tag.isMap() ? tag.node("display").getString("") : tag.getString("");
            CatalogLine.parse(display).ifPresent(line -> keys.add(line.key()));
        }
        int copied = 0;
        Path theirs = folder.resolve("messages");
        if (!keys.isEmpty() && Files.isDirectory(theirs)) {
            try (Stream<Path> files = Files.list(theirs)) {
                for (Path file : files.filter(
                                path -> path.getFileName().toString().matches("messages_.+\\.conf"))
                        .toList()) {
                    copied += copyLines(HoconConfig.load(file), messages.resolve(file.getFileName()), keys);
                }
            } catch (IOException unreadable) {
                logger.warn("Cannot read the uxm-tags messages files; imported tags show their keys", unreadable);
                return;
            }
        }
        mark(marker);
        if (copied > 0) {
            logger.info("Copied {} language lines of uxm-tags tags into the messages files", copied);
        }
    }

    private int copyLines(HoconConfig from, Path to, Set<String> keys) throws IOException {
        @Nullable HoconConfig mine = Files.isRegularFile(to) ? HoconConfig.load(to) : null;
        StringBuilder added = new StringBuilder();
        int count = 0;
        for (String key : keys) {
            Object[] path = (Object[]) key.split("\\.");
            String line = from.nodeAt(path).getString();
            if (line == null || (mine != null && !mine.nodeAt(path).virtual())) {
                continue;
            }
            added.append(key).append(" = ").append(hoconString(line)).append('\n');
            count++;
        }
        if (count > 0) {
            Files.writeString(
                    to,
                    "\n# Read from uxm-tags on the first start.\n" + added,
                    StandardOpenOption.CREATE,
                    StandardOpenOption.APPEND);
        }
        return count;
    }

    private static String hoconString(String text) {
        return "\"" + text.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n") + "\"";
    }

    public void colours(ColourStore colours) {
        Path folder = plugins.resolve("uxmChatColor");
        Path marker = own.resolve(".imported-uxmchatcolor");
        if (!Files.isDirectory(folder) || Files.exists(marker)) {
            return;
        }
        HoconConfig config = HoconConfig.load(folder.resolve("config.conf"));
        StringBuilder file = new StringBuilder(
                "# Presets read from uxm-chat-color on the first start. Edit them here.\npresets {\n");
        int count = 0;
        for (Map.Entry<Object, ? extends ConfigurationNode> entry :
                config.nodeAt("presets").childrenMap().entrySet()) {
            String id = String.valueOf(entry.getKey()).toLowerCase(Locale.ROOT);
            String tag = entry.getValue().node("tag").getString("");
            String name = entry.getValue().node("name").getString(id).replace("\"", "'");
            String permission = entry.getValue().node("permission").getString("uxmchatcolor.preset." + id);
            Optional<String> shape = shape(tag);
            if (shape.isEmpty()) {
                logger.warn("The uxm-chat-color preset {} paints with {}, which has no match here; skipped", id, tag);
                continue;
            }
            file.append("  ")
                    .append(id)
                    .append(" { display = \"")
                    .append(name)
                    .append("\", permission = \"")
                    .append(permission)
                    .append("\", ")
                    .append(shape.get())
                    .append(" }\n");
            count++;
        }
        file.append("}\n");
        try {
            Path imported = own.resolve(ChatFiles.COLOURS_IMPORTED);
            Files.createDirectories(java.util.Objects.requireNonNull(imported.getParent(), "parent"));
            Files.writeString(imported, file.toString());
        } catch (IOException unwritable) {
            logger.warn(
                    "Cannot write " + ChatFiles.COLOURS_IMPORTED + "; the uxm-chat-color presets are not imported",
                    unwritable);
            return;
        }
        int players = 0;
        StorageSettings storage = StorageSettings.read(config, "storage", "chatcolor.db", "uxmchatcolor_");
        try (Database old = storage.open(folder, "uxmChatColor")) {
            List<Map.Entry<String, String>> rows = old.transaction(sql -> sql.query(
                    "SELECT player_id, preset FROM " + storage.table("choice"),
                    statement -> {},
                    row -> Map.entry(row.getString("player_id"), row.getString("preset"))));
            for (Map.Entry<String, String> row : rows) {
                colours.saveChoice(
                        UUID.fromString(row.getKey()),
                        ColourChoice.none().withPreset(row.getValue().toLowerCase(Locale.ROOT)));
                players++;
            }
        } catch (RuntimeException unreadable) {
            logger.warn(
                    "The uxm-chat-color database cannot be read; its players keep no colour: {}",
                    unreadable.toString());
        }
        mark(marker);
        logger.info("Imported {} colour presets and the colours of {} players from uxm-chat-color", count, players);
    }

    static Optional<String> shape(String tag) {
        String written = tag.strip();
        if (written.equals("<rainbow>")) {
            return Optional.of("pattern = rainbow, colours = []");
        }
        Matcher gradient = GRADIENT.matcher(written);
        if (gradient.matches()) {
            List<String> colours = List.of(gradient.group(1).split(":"));
            return Optional.of("pattern = gradient, colours = [" + quoted(colours) + "]");
        }
        Matcher solid = SOLID.matcher(written);
        if (solid.matches()) {
            return Optional.of("pattern = solid, colours = [\"" + solid.group(1) + "\"]");
        }
        return Optional.empty();
    }

    private static String quoted(List<String> colours) {
        return String.join(
                ", ", colours.stream().map(colour -> "\"" + colour + "\"").toList());
    }

    private void mark(Path marker) {
        try {
            Files.writeString(marker, "done\n");
        } catch (IOException unwritable) {
            logger.warn("Cannot write the import marker {}; the import runs again at the next start", marker);
        }
    }
}
