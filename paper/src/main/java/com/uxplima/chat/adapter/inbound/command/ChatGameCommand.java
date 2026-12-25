package com.uxplima.chat.adapter.inbound.command;

import java.util.List;
import java.util.Locale;
import java.util.Objects;

import org.bukkit.entity.Player;

import com.uxplima.chat.adapter.outbound.paper.Players;
import com.uxplima.chat.application.Permissions;
import com.uxplima.chat.application.game.ChatGames;
import com.uxplima.chat.application.message.GameKeys;
import com.uxplima.chat.application.port.GameScoreStore;
import com.uxplima.chat.domain.game.GameKind;
import com.uxplima.uxmlib.command.Sender;
import com.uxplima.uxmlib.command.annotation.SuggestUsing;
import com.uxplima.uxmlib.command.annotation.annotations.Arg;
import com.uxplima.uxmlib.command.annotation.annotations.FromConfig;
import com.uxplima.uxmlib.command.annotation.annotations.Permission;
import com.uxplima.uxmlib.command.annotation.annotations.PlayerOnly;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.text.Text;

@FromConfig(value = ChatGameCommand.KEY, fallbackName = "chatgame", description = "The chat games")
public final class ChatGameCommand {

    public static final String KEY = "chatgame";
    public static final String KINDS = "uxmchat:game-kinds";

    private final ChatGames games;
    private final Players players;
    private final Replies replies;
    private final Scheduler scheduler;

    public ChatGameCommand(ChatGames games, Players players, Replies replies, Scheduler scheduler) {
        this.games = Objects.requireNonNull(games, "games");
        this.players = Objects.requireNonNull(players, "players");
        this.replies = Objects.requireNonNull(replies, "replies");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
    }

    @FromConfig(value = "top", fallbackName = "top", description = "See who won the most games")
    @Permission(Permissions.CHATGAME)
    public void top(Sender sender) {
        scheduler.async(() -> {
            List<GameScoreStore.Score> scores = games.top(10);
            if (scores.isEmpty()) {
                replies.messages().send(sender.bukkit(), GameKeys.TOP_EMPTY);
                return;
            }
            replies.messages().send(sender.bukkit(), GameKeys.TOP_HEADER);
            for (int place = 0; place < scores.size(); place++) {
                GameScoreStore.Score score = scores.get(place);
                replies.messages()
                        .send(
                                sender.bukkit(),
                                GameKeys.TOP_ENTRY,
                                Text.placeholder("place", Integer.toString(place + 1)),
                                Text.placeholder("player", score.name()),
                                Text.placeholder("wins", Integer.toString(score.wins())),
                                Text.placeholder("best", Integer.toString(score.bestStreak())));
            }
        });
    }

    @FromConfig(value = "answer", fallbackName = "answer", description = "Answer a reaction game")
    @Permission(Permissions.CHATGAME)
    @PlayerOnly
    public void answer(Sender sender, @Arg("token") String token) {
        Player me = sender.player().orElseThrow();
        games.answer(players.of(me), token).ifPresent(reply -> replies.send(me, reply));
    }

    @FromConfig(value = "start", fallbackName = "start", description = "Start a game now")
    @Permission(Permissions.CHATGAME_START)
    public void start(Sender sender, @Arg("kind") @SuggestUsing(KINDS) String kind) {
        GameKind chosen;
        try {
            chosen = GameKind.valueOf(kind.toUpperCase(Locale.ROOT).replace('-', '_'));
        } catch (IllegalArgumentException unknown) {
            replies.messages().send(sender.bukkit(), GameKeys.UNKNOWN_KIND, Text.placeholder("input", kind));
            return;
        }
        replies.send(sender.bukkit(), games.start(chosen));
    }
}
