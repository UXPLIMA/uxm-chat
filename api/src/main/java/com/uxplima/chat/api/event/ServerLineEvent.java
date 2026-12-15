package com.uxplima.chat.api.event;

import java.util.Objects;
import java.util.UUID;

import org.bukkit.Bukkit;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

import net.kyori.adventure.text.Component;

public final class ServerLineEvent extends Event {

    private static final HandlerList HANDLERS = new HandlerList();

    public enum Kind {
        JOIN,
        FIRST_JOIN,
        QUIT,
        DEATH,
        KICK,
        ADVANCEMENT,
        NETWORK_JOIN,
        NETWORK_SWITCH,
        NETWORK_QUIT
    }

    private final Kind kind;
    private final UUID player;
    private final String name;
    private final Component line;

    public ServerLineEvent(Kind kind, UUID player, String name, Component line) {
        super(!Bukkit.isPrimaryThread());
        this.kind = Objects.requireNonNull(kind, "kind");
        this.player = Objects.requireNonNull(player, "player");
        this.name = Objects.requireNonNull(name, "name");
        this.line = Objects.requireNonNull(line, "line");
    }

    public Kind kind() {
        return kind;
    }

    public UUID player() {
        return player;
    }

    public String name() {
        return name;
    }

    public Component line() {
        return line;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
