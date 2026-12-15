package com.uxplima.chat.adapter.outbound.storage;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.uxplima.chat.domain.channel.Channel;
import com.uxplima.chat.domain.channel.ChannelId;
import com.uxplima.chat.domain.channel.ChannelKind;
import com.uxplima.chat.domain.channel.ChannelScope;

public final class ChannelJson {

    private static final Gson GSON = new Gson();

    private ChannelJson() {}

    public static String write(Channel channel) {
        JsonObject json = new JsonObject();
        json.addProperty("display-name", channel.displayName());
        json.addProperty("kind", channel.kind().name());
        json.addProperty("scope", channel.scope().name());
        json.addProperty("shortcut", channel.shortcut());
        json.addProperty("marker", channel.marker());
        json.addProperty("radius", channel.radius());
        json.addProperty("send-permission", channel.sendPermission());
        json.addProperty("read-permission", channel.readPermission());
        json.addProperty("max-length", channel.maxLength());
        json.addProperty("slowmode-seconds", channel.slowmode().toSeconds());
        json.addProperty("auto-join", channel.autoJoin());
        json.addProperty("auto-join-permission", channel.autoJoinPermission());
        json.addProperty("sound", channel.sound());
        json.addProperty("allow-here", channel.allowHere());
        json.addProperty("allow-everyone", channel.allowEveryone());
        json.addProperty("format", channel.format());
        json.add("group-formats", GSON.toJsonTree(channel.groupFormats()));
        json.addProperty("staff-listen", channel.staffListen());
        json.addProperty("locked", channel.locked());
        return GSON.toJson(json);
    }

    public static Channel read(String id, String body) {
        JsonObject json = JsonParser.parseString(body).getAsJsonObject();
        Map<String, String> groupFormats = new LinkedHashMap<>();
        if (json.has("group-formats")) {
            json.getAsJsonObject("group-formats")
                    .entrySet()
                    .forEach(entry ->
                            groupFormats.put(entry.getKey(), entry.getValue().getAsString()));
        }
        return new Channel(
                new ChannelId(id),
                text(json, "display-name", id),
                ChannelKind.valueOf(text(json, "kind", "GLOBAL")),
                ChannelScope.valueOf(text(json, "scope", "SERVER")),
                text(json, "shortcut", ""),
                text(json, "marker", ""),
                number(json, "radius", 100),
                text(json, "send-permission", ""),
                text(json, "read-permission", ""),
                number(json, "max-length", 0),
                Duration.ofSeconds(number(json, "slowmode-seconds", 0)),
                flag(json, "auto-join", false),
                text(json, "auto-join-permission", ""),
                text(json, "sound", ""),
                flag(json, "allow-here", false),
                flag(json, "allow-everyone", false),
                text(json, "format", ""),
                groupFormats,
                flag(json, "staff-listen", false),
                flag(json, "locked", false));
    }

    private static String text(JsonObject json, String key, String fallback) {
        return json.has(key) ? json.get(key).getAsString() : fallback;
    }

    private static int number(JsonObject json, String key, int fallback) {
        return json.has(key) ? json.get(key).getAsInt() : fallback;
    }

    private static boolean flag(JsonObject json, String key, boolean fallback) {
        return json.has(key) ? json.get(key).getAsBoolean() : fallback;
    }
}
