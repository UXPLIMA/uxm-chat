package com.uxplima.chat.adapter.inbound.command;

import java.util.Objects;
import java.util.function.Consumer;

import org.bukkit.entity.Player;

import com.uxplima.chat.application.Permissions;
import com.uxplima.uxmlib.command.Sender;
import com.uxplima.uxmlib.command.annotation.annotations.FromConfig;
import com.uxplima.uxmlib.command.annotation.annotations.Permission;
import com.uxplima.uxmlib.command.annotation.annotations.PlayerOnly;
import com.uxplima.uxmlib.command.annotation.annotations.Subcommand;

@FromConfig(value = RecentCommand.KEY, fallbackName = "recent", description = "See the last messages sent to you")
public final class RecentCommand {

    public static final String KEY = "recent";

    private final Consumer<Player> window;

    public RecentCommand(Consumer<Player> window) {
        this.window = Objects.requireNonNull(window, "window");
    }

    @Subcommand("")
    @Permission(Permissions.RECENT)
    @PlayerOnly
    public void open(Sender sender) {
        window.accept(sender.player().orElseThrow());
    }
}
