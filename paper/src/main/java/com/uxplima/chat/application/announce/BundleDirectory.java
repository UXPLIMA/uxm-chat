package com.uxplima.chat.application.announce;

import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;

import com.uxplima.chat.application.port.BundleStore;
import com.uxplima.chat.domain.announce.Bundle;

public final class BundleDirectory {

    private final BundleStore store;
    private final Supplier<List<Bundle>> seed;
    private final Runnable announce;
    private volatile List<Bundle> current = List.of();

    public BundleDirectory(BundleStore store, Supplier<List<Bundle>> seed, Runnable announce) {
        this.store = Objects.requireNonNull(store, "store");
        this.seed = Objects.requireNonNull(seed, "seed");
        this.announce = Objects.requireNonNull(announce, "announce");
    }

    public void reload() {
        List<Bundle> stored = store.all();
        if (stored.isEmpty()) {
            List<Bundle> shipped = seed.get();
            shipped.forEach(store::save);
            stored = shipped;
        }
        this.current = List.copyOf(stored);
    }

    public List<Bundle> current() {
        return current;
    }

    public void save(Bundle bundle) {
        store.save(bundle);
        reload();
        announce.run();
    }

    public void delete(String id) {
        store.delete(id);
        reload();
        announce.run();
    }
}
