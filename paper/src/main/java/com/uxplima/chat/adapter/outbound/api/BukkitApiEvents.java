package com.uxplima.chat.adapter.outbound.api;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.bukkit.plugin.PluginManager;

import net.kyori.adventure.text.Component;

import com.uxplima.chat.api.event.ChatLineEvent;
import com.uxplima.chat.api.event.ChatLineSentEvent;
import com.uxplima.chat.api.event.ChatMentionEvent;
import com.uxplima.chat.api.event.PrivateMessageEvent;
import com.uxplima.chat.api.event.ServerLineEvent;
import com.uxplima.chat.api.event.StaffActionEvent;
import com.uxplima.chat.application.chat.LineObserver;
import com.uxplima.chat.application.chat.Prepared;
import com.uxplima.chat.application.port.ApiEvents;
import com.uxplima.chat.application.port.Chatter;

public final class BukkitApiEvents implements ApiEvents, LineObserver {

    private final PluginManager plugins;

    public BukkitApiEvents(PluginManager plugins) {
        this.plugins = Objects.requireNonNull(plugins, "plugins");
    }

    @Override
    public Optional<String> beforeLine(Chatter speaker, String channel, String text) {
        if (quiet(ChatLineEvent.getHandlerList())) {
            return Optional.of(text);
        }
        ChatLineEvent event = new ChatLineEvent(speaker.id(), channel, text);
        plugins.callEvent(event);
        return event.isCancelled() ? Optional.empty() : Optional.of(event.text());
    }

    @Override
    public void privateMessage(Chatter sender, String toName, String text) {
        if (!quiet(PrivateMessageEvent.getHandlerList())) {
            call(new PrivateMessageEvent(sender.id(), sender.name(), toName, text));
        }
    }

    @Override
    public void serverLine(String kind, UUID player, String name, Component line) {
        if (!quiet(ServerLineEvent.getHandlerList())) {
            call(new ServerLineEvent(ServerLineEvent.Kind.valueOf(kind), player, name, line));
        }
    }

    @Override
    public void staffAction(String staff, String action, String target, String detail) {
        if (!quiet(StaffActionEvent.getHandlerList())) {
            call(new StaffActionEvent(staff, action, target, detail));
        }
    }

    @Override
    public void delivered(Prepared line, List<Chatter> readers, boolean local) {
        UUID id = line.line().id().value();
        UUID sender = line.line().sender();
        String channel = line.channel().id().value();
        if (!quiet(ChatLineSentEvent.getHandlerList())) {
            call(new ChatLineSentEvent(
                    id,
                    sender,
                    line.line().senderName(),
                    channel,
                    line.body().plain(),
                    line.java(),
                    local,
                    line.channel().isNetwork()));
        }
        if (!quiet(ChatMentionEvent.getHandlerList())) {
            for (Chatter reader : readers) {
                if (!reader.id().equals(sender) && line.mentions().players().contains(reader.id())) {
                    call(new ChatMentionEvent(sender, reader.id(), channel, id));
                }
            }
        }
    }

    private static boolean quiet(HandlerList handlers) {
        return handlers.getRegisteredListeners().length == 0;
    }

    private void call(Event event) {
        plugins.callEvent(event);
    }
}
