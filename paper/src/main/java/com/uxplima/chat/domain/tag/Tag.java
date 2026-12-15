package com.uxplima.chat.domain.tag;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.UUID;

public record Tag(
        TagId id,
        TagId category,
        String display,
        List<String> frames,
        int frameMillis,
        String icon,
        int order,
        String permission,
        List<String> groups,
        OptionalInt rankPriority,
        boolean hideWhenLocked,
        String rarity,
        List<TagVariant> variants,
        Optional<TagPrice> price,
        Optional<UUID> author,
        TagState state) {

    public Tag {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(category, "category");
        Objects.requireNonNull(display, "display");
        frames = List.copyOf(frames);
        Objects.requireNonNull(icon, "icon");
        Objects.requireNonNull(permission, "permission");
        groups = groups.stream().map(group -> group.toLowerCase(Locale.ROOT)).toList();
        Objects.requireNonNull(rankPriority, "rankPriority");
        Objects.requireNonNull(rarity, "rarity");
        variants = List.copyOf(variants);
        Objects.requireNonNull(price, "price");
        Objects.requireNonNull(author, "author");
        Objects.requireNonNull(state, "state");
        if (display.isBlank()) {
            throw new IllegalArgumentException("the display of tag " + id + " must not be blank");
        }
        frameMillis = Math.max(100, frameMillis);
    }

    public static Tag playerMade(TagId id, TagId category, String display, UUID author, boolean needsApproval) {
        return new Tag(
                id,
                category,
                display,
                List.of(),
                1000,
                "NAME_TAG",
                Integer.MAX_VALUE,
                "",
                List.of(),
                OptionalInt.empty(),
                true,
                "",
                List.of(),
                Optional.empty(),
                Optional.of(author),
                needsApproval ? TagState.PENDING : TagState.APPROVED);
    }

    public boolean animated() {
        return !frames.isEmpty();
    }

    public String frameAt(long millis) {
        if (frames.isEmpty()) {
            return display;
        }
        int count = frames.size() + 1;
        int index = (int) Math.floorMod(millis / frameMillis, (long) count);
        return index == 0 ? display : frames.get(index - 1);
    }

    public Optional<TagVariant> variant(String variantId) {
        return variants.stream()
                .filter(variant -> variant.id().equals(variantId))
                .findFirst();
    }

    public Tag withState(TagState next) {
        return new Tag(
                id,
                category,
                display,
                frames,
                frameMillis,
                icon,
                order,
                permission,
                groups,
                rankPriority,
                hideWhenLocked,
                rarity,
                variants,
                price,
                author,
                next);
    }
}
