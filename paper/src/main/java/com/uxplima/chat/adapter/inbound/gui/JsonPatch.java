package com.uxplima.chat.adapter.inbound.gui;

import java.util.Optional;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

final class JsonPatch {

    private static final Gson GSON = new Gson();

    private JsonPatch() {}

    static Optional<JsonElement> get(String body, String path) {
        JsonElement at = JsonParser.parseString(body);
        for (String part : path.split("\\.", -1)) {
            if (!at.isJsonObject() || !at.getAsJsonObject().has(part)) {
                return Optional.empty();
            }
            at = at.getAsJsonObject().get(part);
        }
        return at.isJsonNull() ? Optional.empty() : Optional.of(at);
    }

    static String text(String body, String path) {
        return get(body, path)
                .filter(JsonElement::isJsonPrimitive)
                .map(JsonElement::getAsString)
                .orElse("");
    }

    static String set(String body, String path, JsonElement value) {
        JsonObject root = JsonParser.parseString(body).getAsJsonObject();
        String[] parts = path.split("\\.", -1);
        JsonObject at = root;
        for (int index = 0; index < parts.length - 1; index++) {
            if (!at.has(parts[index]) || !at.get(parts[index]).isJsonObject()) {
                at.add(parts[index], new JsonObject());
            }
            at = at.getAsJsonObject(parts[index]);
        }
        at.add(parts[parts.length - 1], value);
        return GSON.toJson(root);
    }

    static String remove(String body, String path) {
        JsonObject root = JsonParser.parseString(body).getAsJsonObject();
        String[] parts = path.split("\\.", -1);
        JsonObject at = root;
        for (int index = 0; index < parts.length - 1; index++) {
            if (!at.has(parts[index]) || !at.get(parts[index]).isJsonObject()) {
                return body;
            }
            at = at.getAsJsonObject(parts[index]);
        }
        at.remove(parts[parts.length - 1]);
        return GSON.toJson(root);
    }

    static JsonElement tree(Object value) {
        return GSON.toJsonTree(value);
    }
}
