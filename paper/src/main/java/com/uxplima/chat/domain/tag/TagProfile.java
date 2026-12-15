package com.uxplima.chat.domain.tag;

import java.util.HashSet;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

public record TagProfile(Optional<Worn> worn, Set<TagId> owned, Set<TagId> favourites) {

    public TagProfile {
        Objects.requireNonNull(worn, "worn");
        owned = Set.copyOf(owned);
        favourites = Set.copyOf(favourites);
    }

    public static TagProfile empty() {
        return new TagProfile(Optional.empty(), Set.of(), Set.of());
    }

    public TagProfile wearing(Optional<Worn> next) {
        return new TagProfile(next, owned, favourites);
    }

    public TagProfile owning(TagId tag) {
        Set<TagId> next = new HashSet<>(owned);
        next.add(tag);
        return new TagProfile(worn, next, favourites);
    }

    public TagProfile losing(TagId tag) {
        Set<TagId> next = new HashSet<>(owned);
        next.remove(tag);
        Optional<Worn> still = worn.filter(held -> !held.tag().equals(tag));
        return new TagProfile(still, next, favourites);
    }

    public TagProfile flipFavourite(TagId tag) {
        Set<TagId> next = new HashSet<>(favourites);
        if (!next.remove(tag)) {
            next.add(tag);
        }
        return new TagProfile(worn, owned, next);
    }
}
