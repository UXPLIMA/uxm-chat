package com.uxplima.chat.bootstrap;

import java.time.Duration;
import java.util.Objects;

import com.uxplima.chat.adapter.inbound.command.SnapshotCommand;
import com.uxplima.chat.adapter.inbound.gui.SnapshotWindow;
import com.uxplima.chat.adapter.outbound.paper.SnapshotTokens;
import com.uxplima.chat.application.snapshot.Snapshots;
import com.uxplima.uxmlib.bedrock.BedrockDetector;
import com.uxplima.uxmlib.bedrock.BedrockScreen;
import com.uxplima.uxmlib.command.annotation.AnnotatedCommands;

final class SnapshotWiring {

    private static final Duration PURGE = Duration.ofMinutes(5);

    private final Core core;
    private final Snapshots snapshots;
    private final SnapshotWindow window;
    private volatile Duration keep;

    SnapshotWiring(Core core, ChatWiring chat) {
        this.core = Objects.requireNonNull(core, "core");
        this.keep = readKeep();
        this.snapshots = new Snapshots(core.stores().snapshots(), () -> keep, core.scheduler()::async, core.clock());
        var server = core.plugin().getServer();
        this.window =
                new SnapshotWindow(core.messages(), BedrockDetector.forServer(server), BedrockScreen.forServer(server));
        String open = "/"
                + core.commands().entryOf(SnapshotCommand.KEY, "chatsnapshot").name();
        SnapshotTokens tokens = new SnapshotTokens(snapshots, core.messages(), () -> open);
        chat.moreTokens().put("inv", tokens);
        chat.moreTokens().put("ender", tokens);
        chat.moreTokens().put("shulker", tokens);
        core.plugin().getServer().getPluginManager().registerEvents(window, core.plugin());
        core.scheduler().asyncTimer(PURGE, PURGE, handle -> snapshots.purge());
        core.settings().afterReload(() -> this.keep = readKeep());
    }

    void registerCommands() {
        if (core.commands().isEnabled(SnapshotCommand.KEY, "chatsnapshot")) {
            AnnotatedCommands.register(
                    core.plugin(),
                    new SnapshotCommand(snapshots, window, core.scheduler(), core.replies()),
                    core.resolvers(),
                    core.scheduler());
        }
    }

    private Duration readKeep() {
        return Duration.ofMinutes(Math.max(1, core.file("config.conf").getInt("snapshots.keep-minutes", 30)));
    }
}
