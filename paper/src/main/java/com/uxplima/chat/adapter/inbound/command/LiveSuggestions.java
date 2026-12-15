package com.uxplima.chat.adapter.inbound.command;

import java.util.Collection;
import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

import io.papermc.paper.command.brigadier.CommandSourceStack;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import com.uxplima.uxmlib.command.annotation.SuggestionSource;

public final class LiveSuggestions implements SuggestionSource {

    private final Supplier<? extends Collection<String>> words;

    public LiveSuggestions(Supplier<? extends Collection<String>> words) {
        this.words = Objects.requireNonNull(words, "words");
    }

    @Override
    public CompletableFuture<Suggestions> suggest(
            CommandContext<CommandSourceStack> context, SuggestionsBuilder builder) {
        String typed = builder.getRemaining().toLowerCase(Locale.ROOT);
        words.get().stream()
                .filter(word -> word.startsWith(typed))
                .sorted()
                .limit(100)
                .forEach(builder::suggest);
        return builder.buildFuture();
    }
}
