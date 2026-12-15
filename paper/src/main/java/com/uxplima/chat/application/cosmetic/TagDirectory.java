package com.uxplima.chat.application.cosmetic;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Supplier;

import com.uxplima.chat.application.port.TagStore;
import com.uxplima.chat.domain.tag.Tag;
import com.uxplima.chat.domain.tag.TagCatalog;
import com.uxplima.chat.domain.tag.TagId;

public final class TagDirectory {

    public record FileParts(TagCatalog shell, List<Tag> seed) {}

    private final TagStore store;
    private final Supplier<FileParts> file;
    private final Runnable announce;
    private volatile TagCatalog current = TagCatalog.empty();

    public TagDirectory(TagStore store, Supplier<FileParts> file, Runnable announce) {
        this.store = Objects.requireNonNull(store, "store");
        this.file = Objects.requireNonNull(file, "file");
        this.announce = Objects.requireNonNull(announce, "announce");
    }

    public void reload() {
        FileParts parts = file.get();
        List<Tag> stored = store.all();
        if (stored.isEmpty() && !parts.seed().isEmpty()) {
            parts.seed().forEach(store::save);
            stored = parts.seed();
        }
        Map<TagId, Tag> tags = new LinkedHashMap<>();
        stored.forEach(tag -> tags.put(tag.id(), tag));
        TagCatalog shell = parts.shell();
        this.current = new TagCatalog(shell.categories(), tags, shell.rarities(), shell.wrapper());
    }

    public TagCatalog current() {
        return current;
    }

    public void save(Tag tag) {
        store.save(tag);
        current = current.with(tag);
        announce.run();
    }

    public void delete(TagId id) {
        store.delete(id);
        current = current.without(id);
        announce.run();
    }
}
