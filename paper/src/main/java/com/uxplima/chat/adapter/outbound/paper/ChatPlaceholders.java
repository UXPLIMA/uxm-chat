package com.uxplima.chat.adapter.outbound.paper;

import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.function.Predicate;

import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;

import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;

import com.uxplima.chat.api.UxmChat;
import com.uxplima.uxmlib.hook.placeholder.PlaceholderProvider;
import com.uxplima.uxmlib.hook.placeholder.RelationalPlaceholderProvider;
import com.uxplima.uxmlib.text.Text;
import com.uxplima.uxmlib.text.message.Messages;
import org.jspecify.annotations.Nullable;

public final class ChatPlaceholders implements PlaceholderProvider, RelationalPlaceholderProvider {

    public static final String IDENTIFIER = "uxmchat";

    private static final Set<String> KNOWN = Set.of(
            "channel",
            "channel_name",
            "channel_name_mini",
            "tag",
            "tag_mini",
            "tag_plain",
            "has_tag",
            "tag_id",
            "nick",
            "colour",
            "color",
            "muted",
            "messages");

    private static final LegacyComponentSerializer LEGACY = LegacyComponentSerializer.builder()
            .character(LegacyComponentSerializer.SECTION_CHAR)
            .hexColors()
            .useUnusualXRepeatedCharacterHexFormat()
            .build();

    public record Sources(
            UxmChat api,
            Function<UUID, Optional<String>> channelName,
            Function<UUID, Optional<String>> tag,
            Function<UUID, Optional<String>> nick,
            Predicate<UUID> messagesOn,
            Predicate<UUID> here) {

        public Sources {
            Objects.requireNonNull(api, "api");
            Objects.requireNonNull(channelName, "channelName");
            Objects.requireNonNull(tag, "tag");
            Objects.requireNonNull(nick, "nick");
            Objects.requireNonNull(messagesOn, "messagesOn");
            Objects.requireNonNull(here, "here");
        }
    }

    private static final int DRAWN = 1024;

    private final Sources sources;
    private final Messages messages;
    private final Map<String, String> drawn = new ConcurrentHashMap<>();

    public ChatPlaceholders(Sources sources, Messages messages) {
        this.sources = Objects.requireNonNull(sources, "sources");
        this.messages = Objects.requireNonNull(messages, "messages");
    }

    @Override
    public @Nullable String onRequest(@Nullable OfflinePlayer player, String parameter) {
        Audience reader = player instanceof Player online ? online : Audience.empty();
        return answer(player, reader, parameter);
    }

    @Override
    public @Nullable String onRequest(Player viewer, Player target, String parameter) {
        return answer(target, viewer, parameter);
    }

    private @Nullable String answer(@Nullable OfflinePlayer player, Audience reader, String parameter) {
        String asked = parameter.toLowerCase(Locale.ROOT);
        if (asked.equals("online")) {
            return Integer.toString(sources.api().networkPlayers().size());
        }
        if (player == null) {
            return null;
        }
        UUID id = player.getUniqueId();
        if (asked.equals("server")) {
            return sources.api().serverOf(id).orElse("");
        }
        if (!sources.here().test(id)) {
            return KNOWN.contains(asked) ? "" : null;
        }
        return switch (asked) {
            case "channel" -> sources.api().channelOf(id).orElse("");
            case "channel_name" -> coloured(read(reader, sources.channelName().apply(id)));
            case "channel_name_mini" -> mini(read(reader, sources.channelName().apply(id)));
            case "tag" -> coloured(read(reader, sources.tag().apply(id)));
            case "tag_mini" -> mini(read(reader, sources.tag().apply(id)));
            case "tag_plain" ->
                read(reader, sources.tag().apply(id))
                        .map(tag -> Text.plain(Text.mini(tag)))
                        .orElse("");
            case "has_tag" -> Boolean.toString(sources.tag().apply(id).isPresent());
            case "tag_id" -> sources.api().tagOf(id).orElse("");
            case "nick" ->
                sources.nick()
                        .apply(id)
                        .map(nick -> coloured(Optional.of(nick)))
                        .orElseGet(() -> name(player));
            case "colour", "color" -> sources.api().colourOf(id).orElse("");
            case "muted" -> Boolean.toString(sources.api().isMuted(id));
            case "messages" -> Boolean.toString(sources.messagesOn().test(id));
            default -> null;
        };
    }

    private Optional<String> read(Audience reader, Optional<String> source) {
        return source.map(text -> messages.expandLine(reader, text));
    }

    private static String mini(Optional<String> source) {
        return source.map(text -> MiniMessage.miniMessage().serialize(Text.mini(text)))
                .orElse("");
    }

    private String coloured(Optional<String> source) {
        if (source.isEmpty()) {
            return "";
        }
        if (drawn.size() > DRAWN) {
            drawn.clear();
        }
        return drawn.computeIfAbsent(source.get(), text -> LEGACY.serialize(Text.mini(text)));
    }

    private static String name(OfflinePlayer player) {
        String name = player.getName();
        return name == null ? "" : name;
    }
}
