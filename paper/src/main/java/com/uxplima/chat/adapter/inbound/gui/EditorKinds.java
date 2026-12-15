package com.uxplima.chat.adapter.inbound.gui;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Pattern;

import org.bukkit.Material;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.uxplima.chat.adapter.outbound.storage.BundleJson;
import com.uxplima.chat.adapter.outbound.storage.ChannelJson;
import com.uxplima.chat.adapter.outbound.storage.TagJson;
import com.uxplima.chat.application.Permissions;
import com.uxplima.chat.application.announce.BundleDirectory;
import com.uxplima.chat.application.channel.ChannelDirectory;
import com.uxplima.chat.application.cosmetic.TagDirectory;
import com.uxplima.chat.application.message.EditorKeys;
import com.uxplima.chat.domain.announce.Announcement;
import com.uxplima.chat.domain.announce.Bundle;
import com.uxplima.chat.domain.channel.Channel;
import com.uxplima.chat.domain.channel.ChannelId;
import com.uxplima.chat.domain.tag.Tag;
import com.uxplima.chat.domain.tag.TagId;

public final class EditorKinds {

    private static final Pattern ID = Pattern.compile("[a-z0-9_-]{1,32}");

    private EditorKinds() {}

    public static ChatEditors.Kind channels(ChannelDirectory directory) {
        Objects.requireNonNull(directory, "directory");
        return new ChatEditors.Kind() {
            @Override
            public String name() {
                return "channels";
            }

            @Override
            public EditorKeys title() {
                return EditorKeys.TITLE_CHANNELS;
            }

            @Override
            public boolean interfaceWords() {
                return true;
            }

            @Override
            public String permission() {
                return Permissions.EDITOR_CHANNELS;
            }

            @Override
            public List<String> ids() {
                return directory.current().all().stream()
                        .map(channel -> channel.id().value())
                        .sorted()
                        .toList();
            }

            @Override
            public Optional<String> json(String id) {
                return find(id).map(ChannelJson::write);
            }

            @Override
            public String display(String id) {
                return find(id).map(Channel::displayName).orElse(id);
            }

            @Override
            public String icon(String id) {
                return "OAK_SIGN";
            }

            @Override
            public void save(String id, String json) {
                directory.save(ChannelJson.read(id, json));
            }

            @Override
            public void delete(String id) {
                directory.delete(new ChannelId(id));
            }

            @Override
            public boolean valid(String id) {
                return ID.matcher(id).matches();
            }

            @Override
            public List<ChatEditors.Field> fields() {
                return List.of(
                        ChatEditors.Field.of(
                                "display-name", ChatEditors.Type.TEXT, EditorKeys.CHANNEL_DISPLAY, Material.NAME_TAG),
                        ChatEditors.Field.choice(
                                "kind", EditorKeys.CHANNEL_KIND, Material.COMPASS, List.of("GLOBAL", "LOCAL", "WORLD")),
                        ChatEditors.Field.choice(
                                "scope", EditorKeys.CHANNEL_SCOPE, Material.ENDER_PEARL, List.of("SERVER", "NETWORK")),
                        ChatEditors.Field.of(
                                "shortcut", ChatEditors.Type.TEXT, EditorKeys.CHANNEL_SHORTCUT, Material.COMMAND_BLOCK),
                        ChatEditors.Field.of(
                                "marker", ChatEditors.Type.TEXT, EditorKeys.CHANNEL_MARKER, Material.FLINT),
                        ChatEditors.Field.of(
                                "radius", ChatEditors.Type.NUMBER, EditorKeys.CHANNEL_RADIUS, Material.SPYGLASS),
                        ChatEditors.Field.of(
                                "send-permission", ChatEditors.Type.TEXT, EditorKeys.CHANNEL_SEND, Material.IRON_DOOR),
                        ChatEditors.Field.of(
                                "read-permission", ChatEditors.Type.TEXT, EditorKeys.CHANNEL_READ, Material.OAK_DOOR),
                        ChatEditors.Field.of(
                                "max-length", ChatEditors.Type.NUMBER, EditorKeys.CHANNEL_LENGTH, Material.STRING),
                        ChatEditors.Field.of(
                                "slowmode-seconds",
                                ChatEditors.Type.NUMBER,
                                EditorKeys.CHANNEL_SLOWMODE,
                                Material.CLOCK),
                        ChatEditors.Field.of(
                                "auto-join", ChatEditors.Type.FLAG, EditorKeys.CHANNEL_AUTO_JOIN, Material.LEVER),
                        ChatEditors.Field.of(
                                "sound", ChatEditors.Type.TEXT, EditorKeys.CHANNEL_SOUND, Material.NOTE_BLOCK),
                        ChatEditors.Field.of(
                                "format", ChatEditors.Type.TEXT, EditorKeys.CHANNEL_FORMAT, Material.WRITABLE_BOOK),
                        ChatEditors.Field.of(
                                "staff-listen",
                                ChatEditors.Type.FLAG,
                                EditorKeys.CHANNEL_STAFF_LISTEN,
                                Material.SPYGLASS),
                        ChatEditors.Field.of(
                                "locked", ChatEditors.Type.FLAG, EditorKeys.CHANNEL_LOCKED, Material.IRON_BARS));
            }

            private Optional<Channel> find(String id) {
                return ID.matcher(id).matches() ? directory.current().byId(new ChannelId(id)) : Optional.empty();
            }
        };
    }

    public static ChatEditors.Kind tags(TagDirectory directory) {
        Objects.requireNonNull(directory, "directory");
        return new ChatEditors.Kind() {
            @Override
            public String name() {
                return "tags";
            }

            @Override
            public EditorKeys title() {
                return EditorKeys.TITLE_TAGS;
            }

            @Override
            public String permission() {
                return Permissions.EDITOR_TAGS;
            }

            @Override
            public List<String> ids() {
                return directory.current().tags().keySet().stream()
                        .map(TagId::value)
                        .sorted()
                        .toList();
            }

            @Override
            public Optional<String> json(String id) {
                return find(id).map(TagJson::write);
            }

            @Override
            public String display(String id) {
                return find(id).map(Tag::display).orElse(id);
            }

            @Override
            public String icon(String id) {
                return find(id).map(Tag::icon).orElse("NAME_TAG");
            }

            @Override
            public void save(String id, String json) {
                directory.save(TagJson.read(id, json));
            }

            @Override
            public void delete(String id) {
                directory.delete(TagId.of(id));
            }

            @Override
            public boolean valid(String id) {
                return TagId.valid(id);
            }

            @Override
            public List<ChatEditors.Field> fields() {
                return List.of(
                        ChatEditors.Field.of(
                                "display", ChatEditors.Type.TEXT, EditorKeys.TAG_DISPLAY, Material.NAME_TAG),
                        ChatEditors.Field.of(
                                "category", ChatEditors.Type.TEXT, EditorKeys.TAG_CATEGORY, Material.BOOKSHELF),
                        ChatEditors.Field.of("icon", ChatEditors.Type.TEXT, EditorKeys.TAG_ICON, Material.ITEM_FRAME),
                        ChatEditors.Field.of("order", ChatEditors.Type.NUMBER, EditorKeys.TAG_ORDER, Material.LADDER),
                        ChatEditors.Field.of(
                                "permission", ChatEditors.Type.TEXT, EditorKeys.TAG_PERMISSION, Material.IRON_DOOR),
                        ChatEditors.Field.of(
                                "rarity", ChatEditors.Type.TEXT, EditorKeys.TAG_RARITY, Material.AMETHYST_SHARD),
                        ChatEditors.Field.of(
                                "hide-when-locked", ChatEditors.Type.FLAG, EditorKeys.TAG_HIDDEN, Material.ENDER_EYE),
                        ChatEditors.Field.of("frames", ChatEditors.Type.LINES, EditorKeys.TAG_FRAMES, Material.CLOCK),
                        ChatEditors.Field.of(
                                "price.currency",
                                ChatEditors.Type.TEXT,
                                EditorKeys.TAG_PRICE_CURRENCY,
                                Material.GOLD_INGOT),
                        ChatEditors.Field.of(
                                "price.amount",
                                ChatEditors.Type.TEXT,
                                EditorKeys.TAG_PRICE_AMOUNT,
                                Material.GOLD_NUGGET),
                        ChatEditors.Field.of(
                                "price.conditions", ChatEditors.Type.LINES, EditorKeys.TAG_CONDITIONS, Material.PAPER),
                        ChatEditors.Field.actions(
                                "price.on-success", EditorKeys.TAG_ON_SUCCESS, Material.FIREWORK_ROCKET));
            }

            private Optional<Tag> find(String id) {
                return TagId.valid(id) ? directory.current().byId(TagId.of(id)) : Optional.empty();
            }
        };
    }

    public static ChatEditors.Kind bundles(BundleDirectory directory) {
        Objects.requireNonNull(directory, "directory");
        return new ChatEditors.Kind() {
            @Override
            public String name() {
                return "bundles";
            }

            @Override
            public EditorKeys title() {
                return EditorKeys.TITLE_BUNDLES;
            }

            @Override
            public String permission() {
                return Permissions.EDITOR_ANNOUNCEMENTS;
            }

            @Override
            public List<String> ids() {
                return directory.current().stream().map(Bundle::id).sorted().toList();
            }

            @Override
            public Optional<String> json(String id) {
                return find(id).map(BundleJson::write);
            }

            @Override
            public String display(String id) {
                return id;
            }

            @Override
            public String icon(String id) {
                return "GOAT_HORN";
            }

            @Override
            public void save(String id, String json) {
                directory.save(BundleJson.read(id, json));
            }

            @Override
            public void delete(String id) {
                directory.delete(id);
            }

            @Override
            public boolean valid(String id) {
                return ID.matcher(id).matches();
            }

            @Override
            public List<ChatEditors.Field> fields() {
                return List.of(
                        ChatEditors.Field.of(
                                "interval-seconds",
                                ChatEditors.Type.NUMBER,
                                EditorKeys.BUNDLE_INTERVAL,
                                Material.CLOCK),
                        ChatEditors.Field.of(
                                "random", ChatEditors.Type.FLAG, EditorKeys.BUNDLE_RANDOM, Material.COMPARATOR),
                        ChatEditors.Field.of("from", ChatEditors.Type.TEXT, EditorKeys.BUNDLE_FROM, Material.SUNFLOWER),
                        ChatEditors.Field.of("until", ChatEditors.Type.TEXT, EditorKeys.BUNDLE_UNTIL, Material.LANTERN),
                        new ChatEditors.Field(
                                "announcements",
                                ChatEditors.Type.LINES,
                                EditorKeys.BUNDLE_LINES,
                                Material.GOAT_HORN,
                                List.of(),
                                Optional.of(EditorKinds::firstLines),
                                Optional.of(EditorKinds::withFirstLines),
                                false));
            }

            private Optional<Bundle> find(String id) {
                return directory.current().stream()
                        .filter(bundle -> bundle.id().equals(id))
                        .findFirst();
            }
        };
    }

    public static ChatEditors.Kind announcements(BundleDirectory directory) {
        Objects.requireNonNull(directory, "directory");
        return new ChatEditors.Kind() {
            @Override
            public String name() {
                return "announcements";
            }

            @Override
            public EditorKeys title() {
                return EditorKeys.TITLE_ANNOUNCEMENTS;
            }

            @Override
            public String permission() {
                return Permissions.EDITOR_ANNOUNCEMENTS;
            }

            @Override
            public List<String> ids() {
                List<String> out = new ArrayList<>();
                directory.current().stream()
                        .sorted(Comparator.comparing(Bundle::id))
                        .forEach(
                                bundle -> bundle.announcements().forEach(one -> out.add(bundle.id() + "/" + one.id())));
                return List.copyOf(out);
            }

            @Override
            public Optional<String> json(String id) {
                return bundle(id)
                        .flatMap(bundle -> entry(BundleJson.write(bundle), announcementName(id)))
                        .map(JsonObject::toString);
            }

            @Override
            public String display(String id) {
                return id;
            }

            @Override
            public String icon(String id) {
                return json(id).map(body -> JsonPatch.text(body, "enabled"))
                                .filter("false"::equals)
                                .isPresent()
                        ? "GRAY_DYE"
                        : "GOAT_HORN";
            }

            @Override
            public void save(String id, String json) {
                String name = announcementName(id);
                JsonObject written = JsonParser.parseString(json).getAsJsonObject();
                written.addProperty("id", name);
                if (!written.has("lines") || written.getAsJsonArray("lines").isEmpty()) {
                    JsonArray lines = new JsonArray();
                    lines.add("<body>" + name);
                    written.add("lines", lines);
                }
                String body = bundle(id).map(BundleJson::write).orElse("{\"interval-seconds\":300}");
                JsonArray before = JsonPatch.get(body, "announcements")
                        .filter(JsonElement::isJsonArray)
                        .map(JsonElement::getAsJsonArray)
                        .orElseGet(JsonArray::new);
                JsonArray after = new JsonArray();
                boolean replaced = false;
                for (JsonElement element : before) {
                    if (element.getAsJsonObject().has("id")
                            && element.getAsJsonObject().get("id").getAsString().equals(name)) {
                        after.add(written);
                        replaced = true;
                    } else {
                        after.add(element);
                    }
                }
                if (!replaced) {
                    after.add(written);
                }
                directory.save(BundleJson.read(bundleId(id), JsonPatch.set(body, "announcements", after)));
            }

            @Override
            public void delete(String id) {
                bundle(id).ifPresent(bundle -> {
                    List<Announcement> kept = bundle.announcements().stream()
                            .filter(one -> !one.id().equals(announcementName(id)))
                            .toList();
                    if (kept.isEmpty()) {
                        directory.delete(bundle.id());
                    } else {
                        directory.save(new Bundle(
                                bundle.id(), bundle.interval(), bundle.random(), bundle.from(), bundle.until(), kept));
                    }
                });
            }

            @Override
            public boolean valid(String id) {
                int slash = id.indexOf('/');
                return slash > 0
                        && ID.matcher(id.substring(0, slash)).matches()
                        && ID.matcher(id.substring(slash + 1)).matches();
            }

            @Override
            public List<ChatEditors.Field> fields() {
                return List.of(
                        ChatEditors.Field.of(
                                "lines", ChatEditors.Type.LINES, EditorKeys.ANNOUNCEMENT_LINES, Material.WRITABLE_BOOK),
                        ChatEditors.Field.of(
                                "enabled", ChatEditors.Type.FLAG, EditorKeys.ANNOUNCEMENT_ENABLED, Material.LEVER),
                        ChatEditors.Field.of(
                                "centred", ChatEditors.Type.FLAG, EditorKeys.ANNOUNCEMENT_CENTRED, Material.ITEM_FRAME),
                        ChatEditors.Field.of(
                                "surfaces",
                                ChatEditors.Type.LINES,
                                EditorKeys.ANNOUNCEMENT_SURFACES,
                                Material.PAINTING),
                        ChatEditors.Field.of(
                                "sound", ChatEditors.Type.TEXT, EditorKeys.ANNOUNCEMENT_SOUND, Material.NOTE_BLOCK),
                        ChatEditors.Field.of(
                                "condition",
                                ChatEditors.Type.TEXT,
                                EditorKeys.ANNOUNCEMENT_CONDITION,
                                Material.COMPARATOR),
                        ChatEditors.Field.of(
                                "permission",
                                ChatEditors.Type.TEXT,
                                EditorKeys.ANNOUNCEMENT_PERMISSION,
                                Material.NAME_TAG),
                        ChatEditors.Field.of(
                                "worlds", ChatEditors.Type.LINES, EditorKeys.ANNOUNCEMENT_WORLDS, Material.GRASS_BLOCK),
                        ChatEditors.Field.of(
                                "min-online",
                                ChatEditors.Type.NUMBER,
                                EditorKeys.ANNOUNCEMENT_MIN_ONLINE,
                                Material.PLAYER_HEAD),
                        ChatEditors.Field.of(
                                "min-playtime-minutes",
                                ChatEditors.Type.NUMBER,
                                EditorKeys.ANNOUNCEMENT_MIN_PLAYTIME,
                                Material.CLOCK),
                        ChatEditors.Field.of(
                                "once-per-session",
                                ChatEditors.Type.FLAG,
                                EditorKeys.ANNOUNCEMENT_ONCE,
                                Material.ENDER_EYE));
            }

            private Optional<Bundle> bundle(String id) {
                String wanted = bundleId(id);
                return directory.current().stream()
                        .filter(bundle -> bundle.id().equals(wanted))
                        .findFirst();
            }
        };
    }

    private static String bundleId(String id) {
        int slash = id.indexOf('/');
        return slash < 0 ? id : id.substring(0, slash);
    }

    private static String announcementName(String id) {
        int slash = id.indexOf('/');
        return slash < 0 ? id : id.substring(slash + 1);
    }

    static Optional<JsonObject> entry(String body, String name) {
        return JsonPatch.get(body, "announcements")
                .filter(JsonElement::isJsonArray)
                .flatMap(array -> {
                    for (JsonElement element : array.getAsJsonArray()) {
                        JsonObject entry = element.getAsJsonObject();
                        if (entry.has("id") && entry.get("id").getAsString().equals(name)) {
                            return Optional.of(entry);
                        }
                    }
                    return Optional.empty();
                });
    }

    static List<String> firstLines(String body) {
        List<String> out = new ArrayList<>();
        JsonPatch.get(body, "announcements").filter(JsonElement::isJsonArray).ifPresent(array -> {
            for (JsonElement element : array.getAsJsonArray()) {
                JsonObject entry = element.getAsJsonObject();
                JsonArray lines = entry.has("lines") ? entry.getAsJsonArray("lines") : new JsonArray();
                out.add(lines.isEmpty() ? "" : lines.get(0).getAsString());
            }
        });
        return List.copyOf(out);
    }

    static String withFirstLines(String body, List<String> written) {
        JsonArray before = JsonPatch.get(body, "announcements")
                .filter(JsonElement::isJsonArray)
                .map(JsonElement::getAsJsonArray)
                .orElseGet(JsonArray::new);
        JsonArray after = new JsonArray();
        for (int index = 0; index < written.size(); index++) {
            JsonObject entry = index < before.size()
                    ? JsonParser.parseString(before.get(index).toString()).getAsJsonObject()
                    : new JsonObject();
            if (!entry.has("id")) {
                entry.addProperty("id", "a" + (index + 1));
            }
            JsonArray lines = entry.has("lines") ? entry.getAsJsonArray("lines") : new JsonArray();
            JsonArray next = new JsonArray();
            next.add(written.get(index));
            for (int line = 1; line < lines.size(); line++) {
                next.add(lines.get(line));
            }
            entry.add("lines", next);
            after.add(entry);
        }
        return JsonPatch.set(body, "announcements", after);
    }
}
