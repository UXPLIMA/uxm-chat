package com.uxplima.chat.adapter.inbound.command;

import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

import io.papermc.paper.command.brigadier.CommandSourceStack;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import com.uxplima.chat.domain.channel.Channel;
import com.uxplima.chat.domain.channel.ChannelCatalog;
import com.uxplima.uxmlib.command.Sender;
import com.uxplima.uxmlib.command.annotation.SuggestionSource;

public final class ChannelSuggestions implements SuggestionSource {

    private final Supplier<ChannelCatalog> catalog;

    public ChannelSuggestions(Supplier<ChannelCatalog> catalog) {
        this.catalog = Objects.requireNonNull(catalog, "catalog");
    }

    @Override
    public CompletableFuture<Suggestions> suggest(
            CommandContext<CommandSourceStack> context, SuggestionsBuilder builder) {
        String typed = builder.getRemaining().toLowerCase(Locale.ROOT);
        var sender = Sender.of(context.getSource()).bukkit();
        for (Channel channel : catalog.get().all()) {
            boolean readable = channel.readPermission().isEmpty() || sender.hasPermission(channel.readPermission());
            if (readable && channel.id().value().startsWith(typed)) {
                builder.suggest(channel.id().value());
            }
        }
        return builder.buildFuture();
    }
}
