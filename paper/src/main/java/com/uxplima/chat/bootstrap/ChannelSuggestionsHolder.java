package com.uxplima.chat.bootstrap;

import java.util.List;
import java.util.function.Supplier;

import com.uxplima.chat.domain.channel.ChannelCatalog;
import com.uxplima.chat.domain.channel.ChannelId;

final class ChannelSuggestionsHolder implements Supplier<ChannelCatalog> {

    private static final ChannelCatalog NONE = new ChannelCatalog(
            List.of(com.uxplima.chat.adapter.outbound.storage.ChannelJson.read("none", "{}")), new ChannelId("none"));

    private volatile Supplier<ChannelCatalog> source = () -> NONE;

    void set(Supplier<ChannelCatalog> source) {
        this.source = source;
    }

    @Override
    public ChannelCatalog get() {
        return source.get();
    }
}
