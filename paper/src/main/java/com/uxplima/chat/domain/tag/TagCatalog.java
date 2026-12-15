package com.uxplima.chat.domain.tag;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

public record TagCatalog(
        Map<TagId, TagCategory> categories, Map<TagId, Tag> tags, Map<String, String> rarities, String wrapper) {

    public TagCatalog {
        categories = Map.copyOf(categories);
        tags = Map.copyOf(tags);
        rarities = Map.copyOf(rarities);
        Objects.requireNonNull(wrapper, "wrapper");
    }

    public static TagCatalog empty() {
        return new TagCatalog(Map.of(), Map.of(), Map.of(), "<tag> ");
    }

    public Optional<Tag> byId(TagId id) {
        return Optional.ofNullable(tags.get(id));
    }

    public List<TagCategory> sortedCategories() {
        return categories.values().stream()
                .sorted(Comparator.comparingInt(TagCategory::order)
                        .thenComparing(category -> category.id().value()))
                .toList();
    }

    public List<Tag> inCategory(TagId category) {
        return tags.values().stream()
                .filter(tag -> tag.category().equals(category))
                .sorted(Comparator.comparingInt(Tag::order)
                        .thenComparing(tag -> tag.id().value()))
                .toList();
    }

    public List<Tag> search(String text, java.util.function.Function<String, String> plain) {
        String wanted = text.strip().toLowerCase(Locale.ROOT);
        return tags.values().stream()
                .filter(tag -> tag.id().value().contains(wanted)
                        || plain.apply(tag.display()).toLowerCase(Locale.ROOT).contains(wanted))
                .sorted(Comparator.comparingInt(Tag::order)
                        .thenComparing(tag -> tag.id().value()))
                .toList();
    }

    public TagCatalog with(Tag tag) {
        Map<TagId, Tag> next = new LinkedHashMap<>(tags);
        next.put(tag.id(), tag);
        return new TagCatalog(categories, next, rarities, wrapper);
    }

    public TagCatalog without(TagId id) {
        Map<TagId, Tag> next = new LinkedHashMap<>(tags);
        next.remove(id);
        return new TagCatalog(categories, next, rarities, wrapper);
    }
}
