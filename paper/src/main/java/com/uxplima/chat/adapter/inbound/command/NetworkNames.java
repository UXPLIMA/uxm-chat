package com.uxplima.chat.adapter.inbound.command;

import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;

import io.papermc.paper.command.brigadier.CommandSourceStack;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import com.uxplima.chat.application.port.Roster;
import com.uxplima.chat.application.social.PrivateMessages;
import com.uxplima.uxmlib.command.Sender;
import com.uxplima.uxmlib.command.annotation.SuggestionSource;

public final class NetworkNames implements SuggestionSource {

    public static final String KEY = "uxmchat:network-players";

    private final Roster roster;

    public NetworkNames(Roster roster) {
        this.roster = Objects.requireNonNull(roster, "roster");
    }

    @Override
    public CompletableFuture<Suggestions> suggest(
            CommandContext<CommandSourceStack> context, SuggestionsBuilder builder) {
        String typed = builder.getRemaining().toLowerCase(Locale.ROOT);
        boolean seesVanished = Sender.of(context.getSource()).bukkit().hasPermission(PrivateMessages.SEE_VANISHED);
        for (Roster.Entry entry : roster.all()) {
            if ((seesVanished || !entry.vanished())
                    && entry.name().toLowerCase(Locale.ROOT).startsWith(typed)) {
                builder.suggest(entry.name());
            }
        }
        return builder.buildFuture();
    }
}
