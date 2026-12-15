package com.uxplima.chat.adapter.outbound.storage;

import java.time.Duration;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.uxplima.chat.domain.announce.Announcement;
import com.uxplima.chat.domain.announce.Bundle;
import com.uxplima.chat.domain.announce.Surface;

public final class BundleJson {

    private static final Gson GSON = new Gson();

    private BundleJson() {}

    public static String write(Bundle bundle) {
        JsonObject json = new JsonObject();
        json.addProperty("interval-seconds", bundle.interval().toSeconds());
        json.addProperty("random", bundle.random());
        bundle.from().ifPresent(time -> json.addProperty("from", time.toString()));
        bundle.until().ifPresent(time -> json.addProperty("until", time.toString()));
        JsonArray list = new JsonArray();
        for (Announcement announcement : bundle.announcements()) {
            JsonObject entry = new JsonObject();
            entry.addProperty("id", announcement.id());
            entry.add("lines", GSON.toJsonTree(announcement.lines()));
            entry.add(
                    "surfaces",
                    GSON.toJsonTree(announcement.surfaces().stream()
                            .map(Enum::name)
                            .sorted()
                            .toList()));
            entry.addProperty("sound", announcement.sound());
            entry.addProperty("permission", announcement.permission());
            entry.add("worlds", GSON.toJsonTree(announcement.worlds()));
            entry.addProperty("min-online", announcement.minOnline());
            entry.addProperty("min-playtime-minutes", announcement.minPlaytime().toMinutes());
            entry.addProperty("once-per-session", announcement.oncePerSession());
            entry.addProperty("centred", announcement.centred());
            entry.addProperty("enabled", announcement.enabled());
            entry.addProperty("condition", announcement.condition());
            list.add(entry);
        }
        json.add("announcements", list);
        return GSON.toJson(json);
    }

    public static Bundle read(String id, String body) {
        JsonObject json = JsonParser.parseString(body).getAsJsonObject();
        List<Announcement> announcements = new ArrayList<>();
        if (json.has("announcements")) {
            for (JsonElement element : json.getAsJsonArray("announcements")) {
                JsonObject entry = element.getAsJsonObject();
                Set<Surface> surfaces = EnumSet.noneOf(Surface.class);
                texts(entry, "surfaces").forEach(name -> Surface.read(name).ifPresent(surfaces::add));
                announcements.add(new Announcement(
                        text(entry, "id", "a" + announcements.size()),
                        texts(entry, "lines"),
                        surfaces.isEmpty() ? EnumSet.of(Surface.CHAT) : surfaces,
                        text(entry, "sound", ""),
                        text(entry, "permission", ""),
                        texts(entry, "worlds"),
                        entry.has("min-online") ? entry.get("min-online").getAsInt() : 0,
                        Duration.ofMinutes(
                                entry.has("min-playtime-minutes")
                                        ? entry.get("min-playtime-minutes").getAsLong()
                                        : 0),
                        entry.has("once-per-session")
                                && entry.get("once-per-session").getAsBoolean(),
                        entry.has("centred") && entry.get("centred").getAsBoolean(),
                        !entry.has("enabled") || entry.get("enabled").getAsBoolean(),
                        text(entry, "condition", "")));
            }
        }
        return new Bundle(
                id,
                Duration.ofSeconds(
                        json.has("interval-seconds")
                                ? json.get("interval-seconds").getAsLong()
                                : 300),
                json.has("random") && json.get("random").getAsBoolean(),
                json.has("from") ? Optional.of(LocalTime.parse(json.get("from").getAsString())) : Optional.empty(),
                json.has("until")
                        ? Optional.of(LocalTime.parse(json.get("until").getAsString()))
                        : Optional.empty(),
                announcements);
    }

    private static String text(JsonObject json, String key, String fallback) {
        return json.has(key) && !json.get(key).isJsonNull() ? json.get(key).getAsString() : fallback;
    }

    private static List<String> texts(JsonObject json, String key) {
        List<String> out = new ArrayList<>();
        if (json.has(key) && json.get(key).isJsonArray()) {
            json.getAsJsonArray(key).forEach(element -> out.add(element.getAsString()));
        }
        return out;
    }
}
