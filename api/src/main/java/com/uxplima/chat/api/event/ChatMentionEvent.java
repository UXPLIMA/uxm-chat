package com.uxplima.chat.api.event;

import java.util.Objects;
import java.util.UUID;

import org.bukkit.Bukkit;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

public final class ChatMentionEvent extends Event {

    private static final HandlerList HANDLERS = new HandlerList();

    private final UUID sender;
    private final UUID mentioned;
    private final String channel;
    private final UUID lineId;

    public ChatMentionEvent(UUID sender, UUID mentioned, String channel, UUID lineId) {
        super(!Bukkit.isPrimaryThread());
        this.sender = Objects.requireNonNull(sender, "sender");
        this.mentioned = Objects.requireNonNull(mentioned, "mentioned");
        this.channel = Objects.requireNonNull(channel, "channel");
        this.lineId = Objects.requireNonNull(lineId, "lineId");
    }

    public UUID sender() {
        return sender;
    }

    public UUID mentioned() {
        return mentioned;
    }

    public String channel() {
        return channel;
    }

    public UUID lineId() {
        return lineId;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
