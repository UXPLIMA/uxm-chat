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

@FromConfig(value = EmojiCommand.KEY, fallbackName = "emoji", description = "Pick an emoji to copy")
public final class EmojiCommand {

    public static final String KEY = "emoji";

    private final Consumer<Player> window;

    public EmojiCommand(Consumer<Player> window) {
        this.window = Objects.requireNonNull(window, "window");
    }

    @Subcommand("")
    @Permission(Permissions.EMOJI)
    @PlayerOnly
    public void open(Sender sender) {
        window.accept(sender.player().orElseThrow());
    }
}
