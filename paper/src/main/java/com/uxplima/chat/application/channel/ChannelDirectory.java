package com.uxplima.chat.application.channel;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

import com.uxplima.chat.application.port.ChannelStore;
import com.uxplima.chat.domain.channel.Channel;
import com.uxplima.chat.domain.channel.ChannelCatalog;
import com.uxplima.chat.domain.channel.ChannelId;

public final class ChannelDirectory {

    private final ChannelStore store;
    private final List<Consumer<ChannelCatalog>> listeners = new CopyOnWriteArrayList<>();
    private final Runnable announce;
    private volatile ChannelId fallback;
    private volatile ChannelCatalog current;

    public ChannelDirectory(ChannelStore store, ChannelId fallback, List<Channel> shipped, Runnable announce) {
        this.store = Objects.requireNonNull(store, "store");
        this.fallback = Objects.requireNonNull(fallback, "fallback");
        this.announce = Objects.requireNonNull(announce, "announce");
        List<Channel> stored = store.all();
        if (stored.isEmpty()) {
            shipped.forEach(store::save);
            stored = shipped;
        }
        this.current = build(stored);
    }

    public ChannelCatalog current() {
        return current;
    }

    public void onChange(Consumer<ChannelCatalog> listener) {
        listeners.add(Objects.requireNonNull(listener, "listener"));
    }

    public void reload() {
        swap(build(store.all()));
    }

    public void fallback(ChannelId fallback) {
        this.fallback = fallback;
        swap(build(current.all()));
    }

    public void save(Channel channel) {
        ChannelCatalog next = current.with(channel);
        store.save(channel);
        swap(next);
        announce.run();
    }

    public void delete(ChannelId id) {
        ChannelCatalog next = current.without(id);
        store.delete(id);
        swap(next);
        announce.run();
    }

    private ChannelCatalog build(List<Channel> channels) {
        if (channels.stream().anyMatch(channel -> channel.id().equals(fallback))) {
            return new ChannelCatalog(channels, fallback);
        }
        return new ChannelCatalog(
                channels, channels.isEmpty() ? fallback : channels.getFirst().id());
    }

    private void swap(ChannelCatalog next) {
        this.current = next;
        listeners.forEach(listener -> listener.accept(next));
    }
}
