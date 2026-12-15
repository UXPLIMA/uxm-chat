package com.uxplima.chat.bootstrap;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;

import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;

import com.uxplima.chat.adapter.inbound.command.BroadcastCommand;
import com.uxplima.chat.adapter.inbound.command.ClearChatCommand;
import com.uxplima.chat.adapter.inbound.command.HelpOpCommand;
import com.uxplima.chat.adapter.inbound.command.IgnoreCommand;
import com.uxplima.chat.adapter.inbound.command.MailCommand;
import com.uxplima.chat.adapter.inbound.command.MeCommand;
import com.uxplima.chat.adapter.inbound.command.MessageCommand;
import com.uxplima.chat.adapter.inbound.command.NickCommand;
import com.uxplima.chat.adapter.inbound.command.ReplyCommand;
import com.uxplima.chat.adapter.inbound.command.StaffListCommand;
import com.uxplima.chat.api.Features;
import com.uxplima.chat.api.UxmChat;
import com.uxplima.chat.application.chat.ChatRules;
import com.uxplima.chat.application.chat.ChatService;
import com.uxplima.chat.application.chat.Drawings;
import com.uxplima.chat.application.chat.Mentions;
import com.uxplima.chat.application.chat.Prepared;
import com.uxplima.chat.application.message.ChatKeys;
import com.uxplima.chat.application.port.Chatter;
import com.uxplima.chat.application.text.Body;
import com.uxplima.chat.application.text.Escapes;
import com.uxplima.chat.domain.account.AccountKind;
import com.uxplima.chat.domain.channel.Channel;
import com.uxplima.chat.domain.line.ChatLine;
import com.uxplima.chat.domain.line.LineId;
import com.uxplima.uxmlib.text.Text;

final class ApiService implements UxmChat {

    private final Core core;
    private final ChatWiring chat;
    private final CosmeticWiring cosmetics;

    ApiService(Core core, ChatWiring chat, CosmeticWiring cosmetics) {
        this.core = Objects.requireNonNull(core, "core");
        this.chat = Objects.requireNonNull(chat, "chat");
        this.cosmetics = Objects.requireNonNull(cosmetics, "cosmetics");
    }

    @Override
    public Set<String> activeFeatures() {
        Set<String> on = new LinkedHashSet<>(List.of(Features.CHAT_FORMAT, Features.TOGGLE_CHAT));
        if (core.on("private-messages")
                && core.commands().isEnabled(MessageCommand.KEY, "msg")
                && core.commands().isEnabled(ReplyCommand.KEY, "reply")) {
            on.add(Features.PRIVATE_MESSAGES);
        }
        feature(on, "spies", Features.SOCIAL_SPY);
        command(on, "mail", MailCommand.KEY, "mail", Features.MAIL);
        command(on, "helpop", HelpOpCommand.KEY, "helpop", Features.HELPOP);
        feature(on, "announcements", Features.ANNOUNCEMENTS);
        feature(on, "events", Features.JOIN_QUIT);
        command(on, "me", MeCommand.KEY, "me", Features.ME);
        command(on, "ignore", IgnoreCommand.KEY, "ignore", Features.IGNORE);
        command(on, "nicks", NickCommand.KEY, "nick", Features.NICKNAMES);
        command(on, "staff-list", StaffListCommand.KEY, "stafflist", Features.STAFF_LIST);
        if (core.commands().isEnabled(BroadcastCommand.KEY, "broadcast")) {
            on.add(Features.BROADCAST);
        }
        if (core.commands().isEnabled(ClearChatCommand.KEY, "clearchat")) {
            on.add(Features.CLEAR_CHAT);
        }
        return Set.copyOf(on);
    }

    @Override
    public List<ChannelInfo> channels() {
        return chat.rules().channels().all().stream()
                .map(channel -> new ChannelInfo(channel.id().value(), channel.isNetwork()))
                .toList();
    }

    @Override
    public Optional<String> channelOf(UUID player) {
        return core.players()
                .byId(player)
                .map(chatter -> chat.chat()
                        .activeChannel(chatter, chat.rules().channels())
                        .id()
                        .value());
    }

    @Override
    public Optional<String> tagOf(UUID player) {
        return core.players()
                .byId(player)
                .flatMap(chatter -> cosmetics.tags().worn(chatter))
                .map(tag -> tag.value());
    }

    @Override
    public Optional<String> colourOf(UUID player) {
        return core.players()
                .byId(player)
                .flatMap(chatter -> cosmetics.colours().choiceOf(chatter).preset());
    }

    @Override
    public boolean isMuted(UUID player) {
        Instant now = core.clock().instant();
        return chat.mutes()
                .of(player)
                .filter(mute -> mute.until().map(now::isBefore).orElse(true))
                .isPresent();
    }

    @Override
    public Optional<String> serverOf(UUID player) {
        return core.roster().byId(player).filter(entry -> !entry.vanished()).map(entry -> entry.server());
    }

    @Override
    public List<NetworkPlayer> networkPlayers() {
        return core.roster().all().stream()
                .filter(entry -> !entry.vanished())
                .map(entry -> new NetworkPlayer(entry.id(), entry.name(), entry.server()))
                .toList();
    }

    @Override
    public SayResult say(String channelName, String author, String authorId, String text, String source) {
        ChatRules rules = chat.rules();
        Optional<Channel> found = rules.channels().byName(channelName);
        if (found.isEmpty()) {
            return SayResult.NO_CHANNEL;
        }
        Channel channel = found.get();
        Chatter outsider = new Outsider(outsideId(source, authorId), author);
        if (chat.chat().mayOutside(outsider, channel, text).isPresent()) {
            return SayResult.BLOCKED;
        }
        ChatService.Screened screened =
                chat.chat().screen(outsider, text, channel.id().value());
        if (screened.refusal().isPresent()) {
            return SayResult.BLOCKED;
        }
        Optional<String> kept = core.api().beforeLine(outsider, channel.id().value(), screened.text());
        if (kept.isEmpty()) {
            return SayResult.BLOCKED;
        }
        String plain = kept.get();
        Component drawn = core.messages()
                .render(
                        Audience.empty(),
                        ChatKeys.OUTSIDE_LINE,
                        Text.placeholder("source", source),
                        Text.placeholder("author", author),
                        Text.placeholder("text", plain));
        ChatLine line = new ChatLine(
                new LineId(UUID.randomUUID()),
                outsider.id(),
                author,
                channel.id(),
                plain,
                core.server(),
                "",
                0,
                0,
                0,
                core.clock().instant());
        Prepared prepared = new Prepared(
                line,
                channel,
                new Body(plain, List.of(), plain),
                Drawings.same(new Drawings.Drawn(drawn, drawn)),
                new Mentions.Found(List.of(), Set.of(), false, false));
        List<Chatter> readers = chat.readers().of(channel, rules.channels(), outsider.id(), null, rules.worlds());
        chat.delivery().send(prepared, readers);
        chat.delivery().after(outsider, prepared, readers);
        return SayResult.SENT;
    }

    private void command(Set<String> on, String module, String key, String name, String feature) {
        if (core.on(module) && core.commands().isEnabled(key, name)) {
            on.add(feature);
        }
    }

    private void feature(Set<String> on, String module, String feature) {
        if (core.on(module)) {
            on.add(feature);
        }
    }

    private static UUID outsideId(String source, String authorId) {
        UUID hashed = UUID.nameUUIDFromBytes((source + ":" + authorId).getBytes(StandardCharsets.UTF_8));
        return new UUID(0L, hashed.getLeastSignificantBits());
    }

    private record Outsider(UUID id, String name) implements Chatter {

        @Override
        public String displayName() {
            return Escapes.escape(name);
        }

        @Override
        public AccountKind kind() {
            return AccountKind.OFFLINE;
        }

        @Override
        public String world() {
            return "";
        }

        @Override
        public double x() {
            return 0;
        }

        @Override
        public double y() {
            return 0;
        }

        @Override
        public double z() {
            return 0;
        }

        @Override
        public boolean hasPermission(String permission) {
            return false;
        }

        @Override
        public List<String> groups() {
            return List.of();
        }

        @Override
        public boolean vanished() {
            return false;
        }

        @Override
        public boolean bedrock() {
            return false;
        }

        @Override
        public Duration playtime() {
            return Duration.ZERO;
        }

        @Override
        public Audience audience() {
            return Audience.empty();
        }

        @Override
        public <T> T onOwnThread(Supplier<T> work) {
            return work.get();
        }
    }
}
