package com.uxplima.chat.adapter.outbound.config;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;

import com.uxplima.chat.application.Permissions;
import com.uxplima.chat.application.cosmetic.TagDirectory;
import com.uxplima.chat.application.cosmetic.Tags;
import com.uxplima.chat.domain.tag.Tag;
import com.uxplima.chat.domain.tag.TagCatalog;
import com.uxplima.chat.domain.tag.TagCategory;
import com.uxplima.chat.domain.tag.TagId;
import com.uxplima.chat.domain.tag.TagPrice;
import com.uxplima.chat.domain.tag.TagState;
import com.uxplima.chat.domain.tag.TagVariant;
import com.uxplima.uxmlib.config.HoconConfig;
import org.spongepowered.configurate.ConfigurationNode;

public final class TagsFile {

    public record Read(TagDirectory.FileParts parts, Tags.Settings playerMade, List<String> problems) {}

    private TagsFile() {}

    public static Read read(HoconConfig config) {
        List<String> problems = new ArrayList<>();
        Map<TagId, TagCategory> categories = new LinkedHashMap<>();
        int position = 0;
        for (Map.Entry<Object, ? extends ConfigurationNode> entry :
                config.nodeAt("categories").childrenMap().entrySet()) {
            String id = String.valueOf(entry.getKey());
            ConfigurationNode node = entry.getValue();
            if (!TagId.valid(id)) {
                problems.add("tags.conf: the category id " + id + " is not a-z, 0-9, _ and -");
                continue;
            }
            categories.put(
                    TagId.of(id),
                    new TagCategory(
                            TagId.of(id),
                            Nodes.text(node, "display", id),
                            Nodes.text(node, "icon", "BOOK"),
                            Nodes.number(node, "order", position++),
                            Nodes.text(node, "permission", "")));
        }
        TagId fallback = TagId.of(config.getString("player-made.category", "player"));
        categories.putIfAbsent(fallback, new TagCategory(fallback, fallback.value(), "NAME_TAG", 1000, ""));
        Map<String, String> rarities = new LinkedHashMap<>();
        config.nodeAt("rarities")
                .childrenMap()
                .forEach((name, node) -> rarities.put(String.valueOf(name), node.getString("")));
        List<Tag> seed = new ArrayList<>();
        position = 0;
        for (Map.Entry<Object, ? extends ConfigurationNode> entry :
                config.nodeAt("tags").childrenMap().entrySet()) {
            String id = String.valueOf(entry.getKey());
            try {
                seed.add(tag(id, entry.getValue(), position++));
            } catch (IllegalArgumentException broken) {
                problems.add("tags.conf: the tag " + id + " is skipped: " + broken.getMessage());
            }
        }
        TagCatalog shell = new TagCatalog(categories, Map.of(), rarities, config.getString("wrapper", "<tag> "));
        Tags.Settings playerMade = new Tags.Settings(
                config.getBoolean("player-made.approval", true),
                Math.max(1, config.getInt("player-made.max-length", 16)),
                Math.max(0, config.getInt("player-made.per-player", 3)),
                fallback);
        return new Read(new TagDirectory.FileParts(shell, seed), playerMade, problems);
    }

    public static Tag tag(String id, ConfigurationNode node, int position) {
        return tag(id, node, position, Permissions.TAG_FAMILY);
    }

    public static Tag tag(String id, ConfigurationNode node, int position, String permissionPrefix) {
        List<TagVariant> variants = new ArrayList<>();
        node.node("variants")
                .childrenMap()
                .forEach((name, variant) -> variants.add(new TagVariant(
                        String.valueOf(name),
                        Nodes.text(variant, "display", ""),
                        Nodes.text(variant, "permission", Permissions.tagVariant(id, String.valueOf(name))))));
        Optional<TagPrice> price = Optional.empty();
        ConfigurationNode priceNode = node.node("price");
        if (!priceNode.virtual()) {
            price = Optional.of(new TagPrice(
                    Nodes.text(priceNode, "currency", "coins"),
                    Nodes.text(priceNode, "amount", "0"),
                    Nodes.texts(priceNode, "conditions"),
                    Nodes.texts(priceNode, "on-success"),
                    Nodes.texts(priceNode, "on-failure")));
        }
        int rank = Nodes.number(node, "default-priority", Integer.MIN_VALUE);
        return new Tag(
                TagId.of(id),
                TagId.of(Nodes.text(node, "category", "general")),
                Nodes.text(node, "display", ""),
                Nodes.texts(node, "frames"),
                Nodes.number(node, "frame-millis", 1000),
                Nodes.text(node, "icon", "NAME_TAG"),
                Nodes.number(node, "order", position),
                Nodes.text(node, "permission", price.isPresent() ? "" : permissionPrefix + id),
                Nodes.texts(node, "groups"),
                rank == Integer.MIN_VALUE ? OptionalInt.empty() : OptionalInt.of(rank),
                Nodes.flag(node, "hide-when-locked", false),
                Nodes.text(node, "rarity", ""),
                variants,
                price,
                Optional.empty(),
                TagState.APPROVED);
    }
}
