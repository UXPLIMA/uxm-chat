package com.uxplima.chat.adapter.inbound.command;

import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;

import io.papermc.paper.command.brigadier.CommandSourceStack;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import com.uxplima.uxmlib.command.annotation.SuggestionSource;

public final class WordSuggestions implements SuggestionSource {

    private final List<String> words;

    public WordSuggestions(List<String> words) {
        this.words = List.copyOf(words);
    }

    @Override
    public CompletableFuture<Suggestions> suggest(
            CommandContext<CommandSourceStack> context, SuggestionsBuilder builder) {
        String typed = builder.getRemaining().toLowerCase(Locale.ROOT);
        words.stream().filter(word -> word.startsWith(typed)).forEach(builder::suggest);
        return builder.buildFuture();
    }
}
