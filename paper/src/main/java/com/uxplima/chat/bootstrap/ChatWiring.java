package com.uxplima.chat.bootstrap;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BiPredicate;
import java.util.function.Supplier;

import org.bukkit.Material;

import com.uxplima.chat.adapter.inbound.command.ChannelShortcuts;
import com.uxplima.chat.adapter.inbound.listener.ChatListener;
import com.uxplima.chat.adapter.outbound.PluginSettings;
import com.uxplima.chat.adapter.outbound.config.ChannelsFile;
import com.uxplima.chat.adapter.outbound.config.ChatFiles;
import com.uxplima.chat.adapter.outbound.config.EmojisFile;
import com.uxplima.chat.adapter.outbound.config.FiltersFile;
import com.uxplima.chat.adapter.outbound.config.FormatsFile;
import com.uxplima.chat.adapter.outbound.network.BusPlayerNotices;
import com.uxplima.chat.adapter.outbound.network.BusStaffNotifier;
import com.uxplima.chat.adapter.outbound.paper.LoginPlugins;
import com.uxplima.chat.adapter.outbound.paper.PaperTimers;
import com.uxplima.chat.adapter.outbound.paper.PaperTokens;
import com.uxplima.chat.adapter.outbound.paper.PapiPlaceholders;
import com.uxplima.chat.application.channel.ChannelDirectory;
import com.uxplima.chat.application.channel.ChannelService;
import com.uxplima.chat.application.chat.Backlog;
import com.uxplima.chat.application.chat.ChatRules;
import com.uxplima.chat.application.chat.ChatService;
import com.uxplima.chat.application.chat.Decorations;
import com.uxplima.chat.application.chat.Emojis;
import com.uxplima.chat.application.chat.History;
import com.uxplima.chat.application.chat.LineDelivery;
import com.uxplima.chat.application.chat.LineObserver;
import com.uxplima.chat.application.chat.LineRenderer;
import com.uxplima.chat.application.chat.MentionAlerts;
import com.uxplima.chat.application.chat.Mentions;
import com.uxplima.chat.application.chat.ReaderBuffer;
import com.uxplima.chat.application.chat.Readers;
import com.uxplima.chat.application.chat.Tokens;
import com.uxplima.chat.application.moderation.ChatLock;
import com.uxplima.chat.application.moderation.Ladder;
import com.uxplima.chat.application.moderation.Mutes;
import com.uxplima.chat.application.port.AuthGate;
import com.uxplima.chat.application.port.ChatLogStore;
import com.uxplima.chat.application.port.Chatter;
import com.uxplima.chat.application.port.MuteProvider;
import com.uxplima.chat.application.port.TokenSource;
import com.uxplima.chat.domain.channel.ChannelId;
import com.uxplima.chat.domain.channel.WorldGroups;
import com.uxplima.chat.domain.filter.FilterEngine;
import com.uxplima.chat.protocol.LineMessage;
import com.uxplima.chat.protocol.SimpleMessage;
import com.uxplima.chat.protocol.Topics;
import com.uxplima.uxmlib.condition.wallet.BridgedWallet;
import com.uxplima.uxmlib.condition.wallet.Economies;

final class ChatWiring {

    private static final String FILTER_FOLDER = "modules/filters/";

    private final Core core;
    private volatile ChatRules rules;
    private volatile Decorations decorations = Decorations.none();
    private final List<LineObserver> observers = new CopyOnWriteArrayList<>();
    private final Map<String, TokenSource> moreTokens = new ConcurrentHashMap<>();
    private final ChannelDirectory directory;
    private final ChannelService channels;
    private final ChatService chat;
    private final LineDelivery delivery;
    private final ReaderBuffer buffer = new ReaderBuffer();
    private final History history = new History();
    private final Readers readers;
    private final Backlog backlog;
    private final ChatLock lock = new ChatLock();
    private final Mutes mutes;
    private final Ladder ladder;
    private final MentionAlerts alerts;
    private volatile FiltersFile.Read filters;
    private volatile PaperTokens.Settings tokenSettings;
    private final Tokens tokens;
    private final AuthGate auth;
    private final BusStaffNotifier staff;
    private final BusPlayerNotices notices;
    private volatile BiPredicate<Chatter, String> divert = (speaker, typed) -> false;

    ChatWiring(Core core, List<MuteProvider> punishments) {
        this.core = core;
        PluginSettings.Snapshot settings = core.settings().current();
        this.filters = readFilters();
        this.tokenSettings = tokenSettings();
        this.directory = new ChannelDirectory(
                core.stores().channels(),
                new ChannelId(settings.defaultChannel()),
                ChannelsFile.read(core.file(ChatFiles.CHANNELS)),
                () -> core.network().publish(Topics.INVALIDATE, new SimpleMessage("channel", "*", "", "")));
        this.rules = buildRules();
        directory.onChange(catalog -> this.rules = this.rules.withChannels(catalog));
        this.readers = new Readers(
                core.players(),
                core.stores().profiles(),
                core.stores().profiles(),
                core.stores().ignores());
        this.backlog = new Backlog(readers, () -> rules);
        observers.add(backlog);
        observers.add(core.api());
        List<MuteProvider> providers = new ArrayList<>(punishments);
        providers.add(core.stores().mutes());
        this.mutes = new Mutes(providers);
        this.ladder = new Ladder(
                core.stores().profiles(),
                core.clock(),
                filters.rungs(),
                filters.decayPerDay(),
                (player, rung) -> core.effects()
                        .run(
                                player,
                                core.players()
                                        .byId(player)
                                        .map(chatter -> chatter.name())
                                        .orElse(""),
                                rung.actions(),
                                Map.of("points", String.valueOf(rung.points()))));
        this.tokens = new Tokens(
                new PaperTokens(
                        () -> tokenSettings,
                        BridgedWallet.ofServer(Economies.vault(), System.getLogger("uxmChat")),
                        () -> moreTokens,
                        core.clock()),
                settings.tokensPerLine());
        this.staff = new BusStaffNotifier(core.players(), core.messages(), core.network(), AllKeys.finder());
        this.notices = new BusPlayerNotices(
                core.players(), core.roster(), core.messages(), core.network(), AllKeys.finder(), core.server());
        this.auth = core.on("auth") ? new LoginPlugins(core.plugin().getServer(), core.logger()) : player -> true;
        this.chat = new ChatService(
                () -> rules,
                core.stores().profiles(),
                mutes,
                auth,
                lock,
                core.stores().profiles(),
                readers,
                history,
                tokens,
                new LineRenderer(core.meta(), new PapiPlaceholders(), this::style, core.words()),
                () -> decorations,
                ladder,
                staff,
                core.clock(),
                core.server(),
                core::fallbackLocale);
        chat.api(core.api());
        this.alerts = new MentionAlerts(
                core.stores().profiles(),
                core.stores().ignores(),
                core.messages(),
                new PaperTimers(core.scheduler()),
                core.clock(),
                settings.mentions().cooldown(),
                settings.mentions().sound());
        this.delivery = new LineDelivery(
                core.players(),
                buffer,
                alerts,
                core.network(),
                observers,
                core.messages(),
                readers,
                () -> rules,
                core.stores().profiles(),
                core.languages());
        this.channels = new ChannelService(directory, core.stores().profiles());
        if (core.on("chat-log")) {
            observers.add(this::log);
        }
        core.network().on(Topics.LINE, frame -> delivery.receive(LineMessage.decode(frame.payload())));
        core.network().on(Topics.INVALIDATE, frame -> {
            SimpleMessage message = SimpleMessage.decode(frame.payload());
            if (message.kind().equals("channel")) {
                core.scheduler().async(directory::reload);
            }
        });
        core.sessions().onJoin(channels::settle);
        core.players().keep(buffer::addOwn);
        core.sessions().onQuit(chatter -> {
            chat.forget(chatter.id());
            buffer.clear(chatter.id());
            alerts.forget(chatter.id());
        });
        core.plugin()
                .getServer()
                .getPluginManager()
                .registerEvents(
                        new ChatListener(
                                core.players(),
                                chat,
                                delivery,
                                core.messages(),
                                () -> core.settings().current().signed(),
                                (speaker, typed) -> divert.test(speaker, typed)),
                        core.plugin());
        if (core.on("chat-log")) {
            Duration day = Duration.ofDays(1);
            core.scheduler().asyncTimer(Duration.ofMinutes(5), day, handle -> sweepLog());
        }
    }

    void reload() {
        this.filters = readFilters();
        this.tokenSettings = tokenSettings();
        directory.fallback(new ChannelId(core.settings().current().defaultChannel()));
        this.rules = buildRules();
    }

    void registerShortcuts() {
        new ChannelShortcuts(core.players(), channels, chat, delivery, core.replies())
                .register(core.plugin(), directory.current());
    }

    List<String> problems() {
        return filters.problems();
    }

    private ChatRules buildRules() {
        PluginSettings.Snapshot settings = core.settings().current();
        PluginSettings.Mentions mention = settings.mentions();
        Emojis emojis = core.on("emojis") ? EmojisFile.read(core.file(ChatFiles.EMOJIS)) : Emojis.none();
        return new ChatRules(
                directory.current(),
                FormatsFile.read(core.file(ChatFiles.FORMATS)),
                new WorldGroups(settings.worldGroups()),
                core.on("filters") ? filters.engine() : FilterEngine.none(),
                emojis,
                new Mentions(
                        core.roster(),
                        style(mention.style()),
                        mention.bareNames(),
                        core.on("mentions") ? mention.maxPerLine() : 0),
                settings.maxLength(),
                core.on("newcomer") ? settings.newcomerPlaytime() : Duration.ZERO,
                settings.newcomerSlowmode(),
                core.on("rules") ? settings.rulesVersion() : 0,
                settings.nobodyHeard(),
                settings.grammar(),
                settings.stretchLimit(),
                settings.newcomer().badge(),
                core.on("newcomer") ? settings.newcomer().mentions() : -1);
    }

    private FiltersFile.Read readFilters() {
        FiltersFile.Read read = FiltersFile.read(
                core.file(ChatFiles.FILTERS),
                name -> core.lines(FILTER_FOLDER + name),
                ChatFiles.wordFiles(core.folder().resolve(ChatFiles.FILTER_WORDS)).stream()
                        .map(file -> "words/" + file)
                        .toList());
        read.problems().forEach(problem -> core.logger().warn(problem));
        return read;
    }

    private PaperTokens.Settings tokenSettings() {
        var config = core.file("config.conf");
        Map<String, String> names = new java.util.HashMap<>();
        Map<String, String> permissions = new java.util.HashMap<>();
        config.nodeAt("tokens", "kinds").childrenMap().forEach((kind, node) -> {
            if (!node.node("enabled").getBoolean(true)) {
                return;
            }
            String id = String.valueOf(kind);
            permissions.put(id, node.node("permission").getString(""));
            try {
                List<String> words = node.node("names").getList(String.class, List.of(id));
                (words == null ? List.of(id) : words)
                        .forEach(word -> names.put(word.toLowerCase(java.util.Locale.ROOT), id));
            } catch (org.spongepowered.configurate.serialize.SerializationException unreadable) {
                names.put(id, id);
            }
        });
        java.util.Set<String> commands = new java.util.HashSet<>();
        java.util.Set<Material> blocked = java.util.EnumSet.noneOf(Material.class);
        try {
            List<String> allowed = config.nodeAt("tokens", "commands").getList(String.class, List.of());
            if (allowed != null) {
                allowed.forEach(command -> commands.add(command.toLowerCase(java.util.Locale.ROOT)));
            }
            List<String> materials =
                    config.nodeAt("tokens", "item-guard", "blocked").getList(String.class, List.of());
            if (materials != null) {
                materials.forEach(name -> {
                    Material material = Material.matchMaterial(name);
                    if (material != null) {
                        blocked.add(material);
                    }
                });
            }
        } catch (org.spongepowered.configurate.serialize.SerializationException unreadable) {
            core.logger().warn("config.conf: tokens cannot be read in full: {}", unreadable.getMessage());
        }
        return new PaperTokens.Settings(
                names,
                permissions,
                commands,
                config.nodeAt("tokens", "item-guard", "max-bytes").getInt(8192),
                blocked);
    }

    private void log(
            com.uxplima.chat.application.chat.Prepared line,
            List<com.uxplima.chat.application.port.Chatter> readers,
            boolean local) {
        if (!local) {
            return;
        }
        core.stores()
                .chatLog()
                .append(new ChatLogStore.Entry(
                        line.line().id().value(),
                        line.line().sender(),
                        line.line().senderName(),
                        line.channel().id().value(),
                        core.server(),
                        line.body().plain(),
                        line.line().sentAt()));
    }

    private void sweepLog() {
        int days = core.settings().current().retentionDays();
        if (days <= 0) {
            return;
        }
        Instant before = core.clock().instant().minus(Duration.ofDays(days));
        int swept = core.stores().chatLog().sweep(before);
        if (swept > 0) {
            core.logger().info("Swept {} chat log lines older than {} days.", swept, days);
        }
    }

    Tokens tokens() {
        return tokens;
    }

    BusStaffNotifier staff() {
        return staff;
    }

    BusPlayerNotices notices() {
        return notices;
    }

    AuthGate auth() {
        return auth;
    }

    Supplier<Decorations> decorations() {
        return () -> decorations;
    }

    void decorate(Decorations next) {
        this.decorations = Objects.requireNonNull(next, "next");
    }

    void divert(BiPredicate<Chatter, String> taker) {
        this.divert = Objects.requireNonNull(taker, "taker");
    }

    ChatService chat() {
        return chat;
    }

    LineDelivery delivery() {
        return delivery;
    }

    ChannelDirectory directory() {
        return directory;
    }

    ChannelService channels() {
        return channels;
    }

    ChatRules rules() {
        return rules;
    }

    Backlog backlog() {
        return backlog;
    }

    ReaderBuffer buffer() {
        return buffer;
    }

    Readers readers() {
        return readers;
    }

    ChatLock lock() {
        return lock;
    }

    Mutes mutes() {
        return mutes;
    }

    Ladder ladder() {
        return ladder;
    }

    List<LineObserver> observers() {
        return observers;
    }

    String style(String written) {
        return core.styler().tokens(written, core.settings().current().defaultLocale());
    }

    Map<String, TokenSource> moreTokens() {
        return moreTokens;
    }

    FiltersFile.Read filters() {
        return filters;
    }
}
