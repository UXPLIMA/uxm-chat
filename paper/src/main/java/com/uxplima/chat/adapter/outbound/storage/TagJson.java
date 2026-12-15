package com.uxplima.chat.adapter.outbound.storage;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.UUID;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.uxplima.chat.domain.tag.Tag;
import com.uxplima.chat.domain.tag.TagId;
import com.uxplima.chat.domain.tag.TagPrice;
import com.uxplima.chat.domain.tag.TagState;
import com.uxplima.chat.domain.tag.TagVariant;

public final class TagJson {

    private static final Gson GSON = new Gson();

    private TagJson() {}

    public static String write(Tag tag) {
        JsonObject json = new JsonObject();
        json.addProperty("category", tag.category().value());
        json.addProperty("display", tag.display());
        json.add("frames", GSON.toJsonTree(tag.frames()));
        json.addProperty("frame-millis", tag.frameMillis());
        json.addProperty("icon", tag.icon());
        json.addProperty("order", tag.order());
        json.addProperty("permission", tag.permission());
        json.add("groups", GSON.toJsonTree(tag.groups()));
        tag.rankPriority().ifPresent(priority -> json.addProperty("rank-priority", priority));
        json.addProperty("hide-when-locked", tag.hideWhenLocked());
        json.addProperty("rarity", tag.rarity());
        JsonArray variants = new JsonArray();
        for (TagVariant variant : tag.variants()) {
            JsonObject entry = new JsonObject();
            entry.addProperty("id", variant.id());
            entry.addProperty("display", variant.display());
            entry.addProperty("permission", variant.permission());
            variants.add(entry);
        }
        json.add("variants", variants);
        tag.price().ifPresent(price -> {
            JsonObject entry = new JsonObject();
            entry.addProperty("currency", price.currency());
            entry.addProperty("amount", price.amount());
            entry.add("conditions", GSON.toJsonTree(price.conditions()));
            entry.add("on-success", GSON.toJsonTree(price.onSuccess()));
            entry.add("on-failure", GSON.toJsonTree(price.onFailure()));
            json.add("price", entry);
        });
        tag.author().ifPresent(author -> json.addProperty("author", author.toString()));
        json.addProperty("state", tag.state().name());
        return GSON.toJson(json);
    }

    public static Tag read(String id, String body) {
        JsonObject json = JsonParser.parseString(body).getAsJsonObject();
        List<TagVariant> variants = new ArrayList<>();
        if (json.has("variants")) {
            for (JsonElement element : json.getAsJsonArray("variants")) {
                JsonObject entry = element.getAsJsonObject();
                variants.add(new TagVariant(
                        text(entry, "id", ""), text(entry, "display", ""), text(entry, "permission", "")));
            }
        }
        Optional<TagPrice> price = Optional.empty();
        if (json.has("price")) {
            JsonObject entry = json.getAsJsonObject("price");
            price = Optional.of(new TagPrice(
                    text(entry, "currency", ""),
                    text(entry, "amount", "0"),
                    texts(entry, "conditions"),
                    texts(entry, "on-success"),
                    texts(entry, "on-failure")));
        }
        return new Tag(
                new TagId(id),
                TagId.of(text(json, "category", "general")),
                text(json, "display", id),
                texts(json, "frames"),
                json.has("frame-millis") ? json.get("frame-millis").getAsInt() : 1000,
                text(json, "icon", "NAME_TAG"),
                json.has("order") ? json.get("order").getAsInt() : 0,
                text(json, "permission", ""),
                texts(json, "groups"),
                json.has("rank-priority")
                        ? OptionalInt.of(json.get("rank-priority").getAsInt())
                        : OptionalInt.empty(),
                json.has("hide-when-locked") && json.get("hide-when-locked").getAsBoolean(),
                text(json, "rarity", ""),
                variants,
                price,
                json.has("author")
                        ? Optional.of(UUID.fromString(json.get("author").getAsString()))
                        : Optional.empty(),
                TagState.valueOf(text(json, "state", "APPROVED")));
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
