package com.uxplima.chat.adapter.inbound.command;

import java.util.Objects;
import java.util.UUID;

import org.bukkit.entity.Player;

import com.uxplima.chat.adapter.outbound.paper.Players;
import com.uxplima.chat.application.Permissions;
import com.uxplima.chat.application.Reply;
import com.uxplima.chat.application.chat.Quotes;
import com.uxplima.chat.application.message.ChatKeys;
import com.uxplima.uxmlib.command.Sender;
import com.uxplima.uxmlib.command.annotation.annotations.Arg;
import com.uxplima.uxmlib.command.annotation.annotations.FromConfig;
import com.uxplima.uxmlib.command.annotation.annotations.Permission;
import com.uxplima.uxmlib.command.annotation.annotations.PlayerOnly;
import com.uxplima.uxmlib.command.annotation.annotations.Subcommand;

@FromConfig(value = QuoteCommand.KEY, fallbackName = "quote", description = "Quote a message and answer it")
public final class QuoteCommand {

    public static final String KEY = "quote";
    public static final String PERMISSION = Permissions.QUOTE;

    private final Quotes quotes;
    private final Players players;
    private final Replies replies;

    public QuoteCommand(Quotes quotes, Players players, Replies replies) {
        this.quotes = Objects.requireNonNull(quotes, "quotes");
        this.players = Objects.requireNonNull(players, "players");
        this.replies = Objects.requireNonNull(replies, "replies");
    }

    @Subcommand("")
    @Permission(PERMISSION)
    @PlayerOnly
    public void quote(Sender sender, @Arg("line") String line, @Arg(value = "answer", greedy = true) String answer) {
        Player me = sender.player().orElseThrow();
        UUID id;
        try {
            id = UUID.fromString(line);
        } catch (IllegalArgumentException notAnId) {
            replies.send(me, Reply.of(ChatKeys.QUOTE_GONE));
            return;
        }
        quotes.quote(players.of(me), id, answer).ifPresent(refusal -> replies.send(me, refusal));
    }
}
