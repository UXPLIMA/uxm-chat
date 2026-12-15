package com.uxplima.chat.discord;

import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeMap;
import java.util.stream.Collectors;

import com.uxplima.chat.api.UxmChat;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.JDABuilder;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import net.dv8tion.jda.api.entities.emoji.Emoji;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.events.message.MessageReceivedEvent;
import net.dv8tion.jda.api.events.session.ReadyEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import net.dv8tion.jda.api.interactions.commands.build.Commands;
import net.dv8tion.jda.api.interactions.commands.build.SlashCommandData;
import net.dv8tion.jda.api.requests.GatewayIntent;
import org.slf4j.Logger;

final class DiscordBot extends ListenerAdapter implements AutoCloseable {

    private static final String BLOCKED = "🚫";

    private final DiscordSettings settings;
    private final UxmChat chat;
    private final Logger logger;
    private final JDA jda;

    DiscordBot(DiscordSettings settings, UxmChat chat, Logger logger) {
        this.settings = Objects.requireNonNull(settings, "settings");
        this.chat = Objects.requireNonNull(chat, "chat");
        this.logger = Objects.requireNonNull(logger, "logger");
        this.jda = JDABuilder.createLight(
                        settings.token(), EnumSet.of(GatewayIntent.GUILD_MESSAGES, GatewayIntent.MESSAGE_CONTENT))
                .addEventListeners(this)
                .build();
    }

    void post(String discordChannel, String content) {
        TextChannel channel = jda.getTextChannelById(discordChannel);
        if (channel == null || content.isBlank()) {
            return;
        }
        channel.sendMessage(content.length() <= 2000 ? content : content.substring(0, 1999) + ".")
                .setAllowedMentions(List.of())
                .queue(sent -> {}, failed -> logger.warn("Discord refused a message: {}", failed.getMessage()));
    }

    @Override
    public void onReady(ReadyEvent event) {
        List<SlashCommandData> commands = List.of(
                Commands.slash("online", settings.text("online-description", Map.of())),
                Commands.slash("playerlist", settings.text("playerlist-description", Map.of())));
        if (settings.guild().isBlank()) {
            event.getJDA().updateCommands().addCommands(commands).queue();
            return;
        }
        var guild = event.getJDA().getGuildById(settings.guild());
        if (guild == null) {
            logger.warn("The bot is not in the guild {} named in discord.conf.", settings.guild());
            return;
        }
        guild.updateCommands().addCommands(commands).queue();
    }

    @Override
    public void onMessageReceived(MessageReceivedEvent event) {
        if (event.getAuthor().isBot() || event.isWebhookMessage() || !event.isFromGuild()) {
            return;
        }
        Optional<DiscordSettings.Bridge> bridge =
                settings.bridgeForDiscord(event.getChannel().getId()).filter(DiscordSettings.Bridge::toGame);
        if (bridge.isEmpty()) {
            return;
        }
        String text = event.getMessage().getContentDisplay().strip();
        if (text.isEmpty()) {
            return;
        }
        if (text.length() > settings.maxLength()) {
            text = text.substring(0, settings.maxLength());
        }
        Member member = event.getMember();
        String author = member == null ? event.getAuthor().getEffectiveName() : member.getEffectiveName();
        UxmChat.SayResult result = chat.say(
                bridge.get().channel(), author, event.getAuthor().getId(), text, settings.text("source", Map.of()));
        if (result == UxmChat.SayResult.BLOCKED) {
            event.getMessage().addReaction(Emoji.fromUnicode(BLOCKED)).queue(done -> {}, failed -> {});
        } else if (result == UxmChat.SayResult.NO_CHANNEL) {
            logger.warn(
                    "discord.conf bridges the channel {}, which uxmChat does not have.",
                    bridge.get().channel());
        }
    }

    @Override
    public void onSlashCommandInteraction(SlashCommandInteractionEvent event) {
        List<UxmChat.NetworkPlayer> players = chat.networkPlayers();
        Map<String, List<String>> byServer = new TreeMap<>(players.stream()
                .collect(Collectors.groupingBy(
                        UxmChat.NetworkPlayer::server,
                        Collectors.mapping(UxmChat.NetworkPlayer::name, Collectors.toList()))));
        String answer;
        if (players.isEmpty()) {
            answer = settings.text("nobody-online", Map.of());
        } else if (event.getName().equals("online")) {
            String servers = byServer.entrySet().stream()
                    .map(entry -> settings.text(
                            "online-server",
                            Map.of(
                                    "server",
                                    entry.getKey(),
                                    "count",
                                    Integer.toString(entry.getValue().size()))))
                    .collect(Collectors.joining(", "));
            answer = settings.text("online", Map.of("count", Integer.toString(players.size()), "servers", servers));
        } else if (event.getName().equals("playerlist")) {
            answer = byServer.entrySet().stream()
                    .map(entry -> settings.text(
                            "playerlist-server",
                            Map.of(
                                    "server", entry.getKey(),
                                    "count", Integer.toString(entry.getValue().size()),
                                    "names",
                                            String.join(
                                                    ", ",
                                                    entry.getValue().stream()
                                                            .sorted(String.CASE_INSENSITIVE_ORDER)
                                                            .toList()))))
                    .collect(Collectors.joining("\n"));
        } else {
            return;
        }
        event.reply(answer.length() <= 2000 ? answer : answer.substring(0, 1999) + ".")
                .setEphemeral(true)
                .setAllowedMentions(List.of())
                .queue();
    }

    @Override
    public void close() {
        jda.shutdown();
    }
}
