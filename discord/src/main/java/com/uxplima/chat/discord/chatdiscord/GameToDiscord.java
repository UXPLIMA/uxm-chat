package com.uxplima.chat.discord;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;

import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;

import com.uxplima.chat.api.UxmChat;
import com.uxplima.chat.api.event.ChatLineSentEvent;
import com.uxplima.chat.api.event.ServerLineEvent;
import com.uxplima.chat.api.event.StaffActionEvent;

final class GameToDiscord implements Listener {

    private final DiscordSettings settings;
    private final Webhooks webhooks;
    private final Optional<DiscordBot> bot;

    GameToDiscord(DiscordSettings settings, Webhooks webhooks, Optional<DiscordBot> bot) {
        this.settings = Objects.requireNonNull(settings, "settings");
        this.webhooks = Objects.requireNonNull(webhooks, "webhooks");
        this.bot = Objects.requireNonNull(bot, "bot");
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onLine(ChatLineSentEvent event) {
        if (UxmChat.isOutside(event.sender()) || (!event.local() && !settings.postNetworkLines())) {
            return;
        }
        settings.bridgeOf(event.channel())
                .filter(DiscordSettings.Bridge::toDiscord)
                .ifPresent(bridge -> post(
                        bridge.target(),
                        event.senderName(),
                        avatar(event.sender()),
                        event.plain(),
                        settings.text("bot-line", Map.of("name", event.senderName(), "text", event.plain()))));
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onServerLine(ServerLineEvent event) {
        boolean network = event.kind().name().startsWith("NETWORK_");
        if (!settings.events().isSet()
                || !settings.eventKinds().contains(event.kind().name())
                || (network && !settings.postNetworkLines())) {
            return;
        }
        String text = PlainTextComponentSerializer.plainText().serialize(event.line());
        post(settings.events(), event.name(), avatar(event.player()), text, text);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onStaffAction(StaffActionEvent event) {
        if (!settings.moderation().isSet()) {
            return;
        }
        String text = settings.text(
                "moderation",
                Map.of(
                        "staff", event.staff(),
                        "action", event.action(),
                        "target", event.target(),
                        "detail", event.detail()));
        post(settings.moderation(), "", "", text, text);
    }

    private void post(DiscordSettings.Target target, String name, String avatar, String text, String asBot) {
        if (!target.webhook().isBlank()) {
            webhooks.post(target.webhook(), name, avatar, text);
        } else if (!target.discordChannel().isBlank()) {
            bot.ifPresent(running -> running.post(target.discordChannel(), asBot));
        }
    }

    private String avatar(UUID player) {
        return settings.avatar().replace("{uuid}", player.toString());
    }
}
