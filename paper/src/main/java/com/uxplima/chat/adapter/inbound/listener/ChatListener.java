package com.uxplima.chat.adapter.inbound.listener;

import java.util.Objects;
import java.util.function.BiPredicate;
import java.util.function.BooleanSupplier;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;

import io.papermc.paper.event.player.AsyncChatEvent;

import com.uxplima.chat.adapter.outbound.paper.Players;
import com.uxplima.chat.application.chat.ChatService;
import com.uxplima.chat.application.chat.LineDelivery;
import com.uxplima.chat.application.port.Chatter;
import com.uxplima.uxmlib.text.message.Messages;

public final class ChatListener implements Listener {

    private final Players players;
    private final ChatService chat;
    private final LineDelivery delivery;
    private final Messages messages;
    private final BooleanSupplier signed;
    private final BiPredicate<Chatter, String> divert;

    public ChatListener(
            Players players,
            ChatService chat,
            LineDelivery delivery,
            Messages messages,
            BooleanSupplier signed,
            BiPredicate<Chatter, String> divert) {
        this.players = Objects.requireNonNull(players, "players");
        this.chat = Objects.requireNonNull(chat, "chat");
        this.delivery = Objects.requireNonNull(delivery, "delivery");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.signed = Objects.requireNonNull(signed, "signed");
        this.divert = Objects.requireNonNull(divert, "divert");
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onChat(AsyncChatEvent event) {
        Player player = event.getPlayer();
        Chatter speaker = players.of(player);
        String typed = event.signedMessage().message();
        if (divert.test(speaker, typed)) {
            event.setCancelled(true);
            return;
        }
        ChatService.Result result = chat.speak(speaker, typed);
        switch (result) {
            case ChatService.Refused refused -> {
                event.setCancelled(true);
                messages.send(player, refused.refusal().key(), refused.refusal().valuesFor(messages, player));
            }
            case ChatService.Dropped dropped -> event.setCancelled(true);
            case ChatService.Shadowed shadowed -> {
                event.setCancelled(true);
                delivery.sendShadowed(speaker, shadowed.line());
            }
            case ChatService.Sent sent -> {
                if (signed.getAsBoolean()) {
                    event.viewers().clear();
                    event.viewers().add(player.getServer().getConsoleSender());
                    sent.readers().forEach(reader -> event.viewers().add(reader.audience()));
                    event.renderer((source, name, message, viewer) -> viewer instanceof Player reader
                            ? delivery.drawnFor(players.of(reader), sent.line())
                            : sent.line().java());
                    sent.readers().forEach(reader -> delivery.remember(reader, sent.line()));
                } else {
                    event.setCancelled(true);
                    delivery.send(sent.line(), sent.readers());
                    player.getServer()
                            .getConsoleSender()
                            .sendMessage(sent.line().java());
                }
                delivery.after(speaker, sent.line(), sent.readers());
            }
        }
    }
}
