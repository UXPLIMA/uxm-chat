package com.uxplima.chat.api.event;

import java.util.Objects;
import java.util.UUID;

import org.bukkit.Bukkit;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

import net.kyori.adventure.text.Component;

public final class ChatLineSentEvent extends Event {

    private static final HandlerList HANDLERS = new HandlerList();

    private final UUID lineId;
    private final UUID sender;
    private final String senderName;
    private final String channel;
    private final String plain;
    private final Component drawn;
    private final boolean local;
    private final boolean network;

    public ChatLineSentEvent(
            UUID lineId,
            UUID sender,
            String senderName,
            String channel,
            String plain,
            Component drawn,
            boolean local,
            boolean network) {
        super(!Bukkit.isPrimaryThread());
        this.lineId = Objects.requireNonNull(lineId, "lineId");
        this.sender = Objects.requireNonNull(sender, "sender");
        this.senderName = Objects.requireNonNull(senderName, "senderName");
        this.channel = Objects.requireNonNull(channel, "channel");
        this.plain = Objects.requireNonNull(plain, "plain");
        this.drawn = Objects.requireNonNull(drawn, "drawn");
        this.local = local;
        this.network = network;
    }

    public UUID lineId() {
        return lineId;
    }

    public UUID sender() {
        return sender;
    }

    public String senderName() {
        return senderName;
    }

    public String channel() {
        return channel;
    }

    public String plain() {
        return plain;
    }

    public Component drawn() {
        return drawn;
    }

    public boolean local() {
        return local;
    }

    public boolean network() {
        return network;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
