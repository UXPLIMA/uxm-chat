package com.uxplima.chat.api.event;

import java.util.Objects;
import java.util.UUID;

import org.bukkit.Bukkit;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

public final class PrivateMessageEvent extends Event {

    private static final HandlerList HANDLERS = new HandlerList();

    private final UUID sender;
    private final String senderName;
    private final String toName;
    private final String text;

    public PrivateMessageEvent(UUID sender, String senderName, String toName, String text) {
        super(!Bukkit.isPrimaryThread());
        this.sender = Objects.requireNonNull(sender, "sender");
        this.senderName = Objects.requireNonNull(senderName, "senderName");
        this.toName = Objects.requireNonNull(toName, "toName");
        this.text = Objects.requireNonNull(text, "text");
    }

    public UUID sender() {
        return sender;
    }

    public String senderName() {
        return senderName;
    }

    public String toName() {
        return toName;
    }

    public String text() {
        return text;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
