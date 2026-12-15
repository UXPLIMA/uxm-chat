package com.uxplima.chat.bootstrap;

import java.time.Duration;
import java.util.Arrays;
import java.util.Collection;
import java.util.Locale;
import java.util.Objects;

import com.uxplima.chat.adapter.inbound.command.ChatGameCommand;
import com.uxplima.chat.adapter.outbound.config.ChatFiles;
import com.uxplima.chat.adapter.outbound.config.GamesFile;
import com.uxplima.chat.adapter.outbound.network.BusGames;
import com.uxplima.chat.adapter.outbound.paper.PaperConditions;
import com.uxplima.chat.application.game.ChatGames;
import com.uxplima.chat.domain.game.GameKind;
import com.uxplima.uxmlib.command.annotation.AnnotatedCommands;
import com.uxplima.uxmlib.config.HoconConfig;

final class GameWiring {

    private static final Duration TICK = Duration.ofSeconds(2);

    private final Core core;
    private final ChatGames games;
    private volatile GamesFile.Read file;

    GameWiring(Core core, ChatWiring chat) {
        this.core = Objects.requireNonNull(core, "core");
        var scheduler = core.scheduler();
        this.file = read();
        BusGames bus = new BusGames(core.network(), () -> file.hostServer());
        String answer =
                "/" + core.commands().entryOf(ChatGameCommand.KEY, "chatgame").name() + " "
                        + core.commands()
                                .entryOf(
                                        com.uxplima.uxmlib.command.annotation.ConfiguredCommands.branchKey(
                                                ChatGameCommand.KEY, "answer"),
                                        "answer")
                                .name();
        this.games = new ChatGames(
                () -> file.settings(),
                () -> file.maker(),
                core.players(),
                core.messages(),
                core.stores().gameScores(),
                new PaperConditions(core.plugin().getServer(), core.effects(), core.logger()),
                bus,
                scheduler::async,
                () -> answer,
                core.clock());
        if (core.on("games")) {
            bus.listen(games, scheduler);
            chat.observers().add(games);
            scheduler.asyncTimer(TICK, TICK, handle -> games.tick());
            file.problems().forEach(problem -> core.logger().warn(problem));
        }
        core.settings().afterReload(() -> this.file = read());
    }

    void registerCommands() {
        if (core.on("games") && core.commands().isEnabled(ChatGameCommand.KEY, "chatgame")) {
            AnnotatedCommands.register(
                    core.plugin(),
                    new ChatGameCommand(games, core.players(), core.replies(), core.scheduler()),
                    core.resolvers(),
                    core.scheduler());
        }
    }

    static Collection<String> kinds() {
        return Arrays.stream(GameKind.values())
                .map(kind -> kind.name().toLowerCase(Locale.ROOT).replace('_', '-'))
                .toList();
    }

    private GamesFile.Read read() {
        return GamesFile.read(HoconConfig.load(core.folder().resolve(ChatFiles.GAMES)), core.folder());
    }
}
