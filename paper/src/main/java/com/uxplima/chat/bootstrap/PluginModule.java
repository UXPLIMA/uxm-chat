package com.uxplima.chat.bootstrap;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.java.JavaPlugin;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;

import com.uxplima.chat.adapter.inbound.command.AdminCommand;
import com.uxplima.chat.adapter.inbound.command.AnnouncementsCommand;
import com.uxplima.chat.adapter.inbound.command.BossBarCommand;
import com.uxplima.chat.adapter.inbound.command.ChannelCommand;
import com.uxplima.chat.adapter.inbound.command.ChannelSuggestions;
import com.uxplima.chat.adapter.inbound.command.ChatCommand;
import com.uxplima.chat.adapter.inbound.command.ChatGameCommand;
import com.uxplima.chat.adapter.inbound.command.ColourCommand;
import com.uxplima.chat.adapter.inbound.command.EditorCommand;
import com.uxplima.chat.adapter.inbound.command.EmojiCommand;
import com.uxplima.chat.adapter.inbound.command.IgnoreCommand;
import com.uxplima.chat.adapter.inbound.command.LanguageSuggestions;
import com.uxplima.chat.adapter.inbound.command.LiveSuggestions;
import com.uxplima.chat.adapter.inbound.command.MacroCommand;
import com.uxplima.chat.adapter.inbound.command.NetworkNames;
import com.uxplima.chat.adapter.inbound.command.QuoteCommand;
import com.uxplima.chat.adapter.inbound.command.RecentCommand;
import com.uxplima.chat.adapter.inbound.command.Replies;
import com.uxplima.chat.adapter.inbound.command.TagCommand;
import com.uxplima.chat.adapter.inbound.command.WordSuggestions;
import com.uxplima.chat.adapter.inbound.gui.ChatEditors;
import com.uxplima.chat.adapter.inbound.gui.ColourMenu;
import com.uxplima.chat.adapter.inbound.gui.EditorKinds;
import com.uxplima.chat.adapter.inbound.gui.EmojiMenu;
import com.uxplima.chat.adapter.inbound.gui.SettingsMenu;
import com.uxplima.chat.adapter.inbound.gui.SocialMenus;
import com.uxplima.chat.adapter.inbound.gui.TagMenus;
import com.uxplima.chat.adapter.inbound.listener.LanguageListener;
import com.uxplima.chat.adapter.inbound.listener.SessionListener;
import com.uxplima.chat.adapter.outbound.PluginSettings;
import com.uxplima.chat.adapter.outbound.api.BukkitApiEvents;
import com.uxplima.chat.adapter.outbound.config.ChatFiles;
import com.uxplima.chat.adapter.outbound.legacy.LegacyImport;
import com.uxplima.chat.adapter.outbound.network.Buses;
import com.uxplima.chat.adapter.outbound.network.Network;
import com.uxplima.chat.adapter.outbound.network.NetworkRoster;
import com.uxplima.chat.adapter.outbound.paper.CachedMutes;
import com.uxplima.chat.adapter.outbound.paper.ChatPlaceholders;
import com.uxplima.chat.adapter.outbound.paper.Effects;
import com.uxplima.chat.adapter.outbound.paper.LuckPermsMeta;
import com.uxplima.chat.adapter.outbound.paper.PermissionGroups;
import com.uxplima.chat.adapter.outbound.paper.Players;
import com.uxplima.chat.adapter.outbound.paper.PunishmentPlugins;
import com.uxplima.chat.adapter.outbound.storage.PlayerCache;
import com.uxplima.chat.adapter.outbound.storage.Stores;
import com.uxplima.chat.api.UxmChat;
import com.uxplima.chat.application.Permissions;
import com.uxplima.chat.application.chat.Quotes;
import com.uxplima.chat.application.message.ChatKeys;
import com.uxplima.chat.application.port.Chatter;
import com.uxplima.chat.application.port.Meta;
import com.uxplima.chat.domain.account.NameRecord;
import com.uxplima.chat.domain.colour.Modifier;
import com.uxplima.chat.domain.settings.Toggle;
import com.uxplima.chat.protocol.PresenceMessage;
import com.uxplima.chat.protocol.Topics;
import com.uxplima.uxmlib.bedrock.BedrockDetector;
import com.uxplima.uxmlib.command.annotation.AnnotatedCommands;
import com.uxplima.uxmlib.command.annotation.CommandMessages;
import com.uxplima.uxmlib.command.annotation.ConfiguredCommands;
import com.uxplima.uxmlib.command.annotation.ParamResolvers;
import com.uxplima.uxmlib.command.annotation.annotations.FromConfig;
import com.uxplima.uxmlib.condition.wallet.BridgedWallet;
import com.uxplima.uxmlib.condition.wallet.Economies;
import com.uxplima.uxmlib.config.HoconConfig;
import com.uxplima.uxmlib.gui.Guis;
import com.uxplima.uxmlib.hook.placeholder.PlaceholderExpansions;
import com.uxplima.uxmlib.hook.placeholder.PlaceholderRegistry;
import com.uxplima.uxmlib.scheduler.PaperScheduler;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.scheduler.TaskHandle;
import com.uxplima.uxmlib.storage.migration.MigrationResources;
import com.uxplima.uxmlib.storage.sql.Database;
import com.uxplima.uxmlib.storage.sql.StorageCopy;
import com.uxplima.uxmlib.storage.sql.StorageSettings;
import com.uxplima.uxmlib.text.language.FilePlayerLanguages;
import com.uxplima.uxmlib.text.language.LanguageChoices;
import com.uxplima.uxmlib.text.language.LanguageFileUpdates;
import com.uxplima.uxmlib.text.language.LanguageResolver;
import com.uxplima.uxmlib.text.language.LanguageServices;
import com.uxplima.uxmlib.text.language.Languages;
import com.uxplima.uxmlib.text.message.MessageCatalog;
import com.uxplima.uxmlib.text.message.Messages;
import com.uxplima.uxmlib.text.style.Styler;
import com.uxplima.uxmlib.text.style.Theme;
import com.uxplima.uxmlib.text.style.ThemeFiles;
import org.jspecify.annotations.Nullable;
import org.spongepowered.configurate.ConfigurateException;

final class PluginModule {

    private static final String MESSAGES = "messages";

    private static final String THEME_FOLDER = "uxmTheme";

    private static final Duration SAVE_PERIOD = Duration.ofMinutes(5);

    private final JavaPlugin plugin;
    private final PluginSettings settings;

    private @Nullable Styler styler;

    private @Nullable Messages messages;

    private volatile Languages languages;

    private @Nullable FilePlayerLanguages store;

    private @Nullable TaskHandle saveTask;

    private @Nullable Database database;

    private @Nullable Network network;

    private @Nullable Runnable unpublish;

    private @Nullable ChatWiring chat;

    private final List<PlayerCache> caches = new CopyOnWriteArrayList<>();

    private volatile Function<UUID, Optional<String>> nicks = player -> Optional.empty();

    private volatile Consumer<Player> settingsMenu = player -> {};

    private @Nullable MenuWiring menuWiring;
    private @Nullable StaffWiring staffWiring;
    private @Nullable SurfacesWiring surfacesWiring;

    private volatile Supplier<Collection<String>> tagIds = List::of;

    private volatile Supplier<Collection<String>> announcementIds = List::of;

    private volatile Supplier<Collection<String>> colourIds = List::of;

    static final String STAFF = Permissions.STAFF;

    private static final String MIGRATIONS = "db/migration";

    PluginModule(JavaPlugin plugin) {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
        Path dataFolder = plugin.getDataFolder().toPath();
        extractDefaults(dataFolder);
        this.settings = new PluginSettings(dataFolder.resolve("config.conf"));
        if (settings.current().on("tags")) {
            new LegacyImport(
                            Objects.requireNonNull(dataFolder.getParent(), "plugins folder"),
                            dataFolder,
                            plugin.getSLF4JLogger())
                    .tagWords(dataFolder.resolve(MESSAGES));
        }
        this.languages = readLanguages();
    }

    void wire() {
        Scheduler scheduler = new PaperScheduler(plugin);
        Clock clock = Clock.system(settings.current().zone());
        Server server = plugin.getServer();
        reportLanguageProblems();

        FilePlayerLanguages chosen =
                FilePlayerLanguages.loadedFrom(plugin.getDataFolder().toPath().resolve("languages.conf"));
        this.store = chosen;

        LanguageResolver resolver =
                new LanguageResolver(() -> settings.current().language(), chosen, LanguageServices::registered);

        Messages messages = new Messages(styledCatalog(), resolver);
        this.messages = messages;
        settings.afterReload(this::reload);

        LanguageChoices choices = new LanguageChoices(
                this::foundLocales, resolver, settings.current().language());

        server.getPluginManager().registerEvents(new LanguageListener(resolver), plugin);
        this.saveTask = scheduler.asyncTimer(SAVE_PERIOD, SAVE_PERIOD, handle -> saveChoices());
        Guis.install(plugin, scheduler);

        Database database = openDatabase();
        this.database = database;
        Stores stores = new Stores(database, settings.current().storage(), scheduler, plugin.getSLF4JLogger(), clock);
        Network network = settings.current().on("network")
                ? new Network(
                        Buses.open(settings.current().network(), plugin.getSLF4JLogger()), plugin.getSLF4JLogger())
                : Network.single(plugin.getSLF4JLogger());
        this.network = network;

        BedrockDetector bedrock = BedrockDetector.forServer(server);
        plugin.getSLF4JLogger().info("Bedrock players are recognised through: {}", bedrock.backend());
        Meta meta;
        Function<Chatter, List<String>> groups;
        if (server.getPluginManager().isPluginEnabled("LuckPerms")) {
            LuckPermsMeta luckPerms = new LuckPermsMeta();
            meta = luckPerms;
            groups = luckPerms::groups;
        } else {
            List<String> ranked = groupOrder();
            PermissionGroups byPermission = new PermissionGroups(() -> ranked);
            meta = byPermission;
            groups = byPermission::groups;
        }
        Players players = new Players(
                server,
                scheduler,
                bedrock,
                groups,
                id -> nicks.apply(id),
                () -> settings.current().proxyOnline());
        NetworkRoster roster = new NetworkRoster(players, settings.current().serverName(), clock, STAFF);
        network.on(Topics.PRESENCE, frame -> roster.heard(PresenceMessage.decode(frame.payload())));
        Runnable announce = () -> network.publish(Topics.PRESENCE, roster.mine().encode());
        scheduler.asyncTimer(Duration.ofSeconds(5), Duration.ofSeconds(30), handle -> announce.run());

        Effects effects = new Effects(
                server,
                scheduler,
                BridgedWallet.ofServer(Economies.vault(), System.getLogger("uxmChat")),
                System.getLogger("uxmChat"),
                styler(),
                messages);
        SessionListener sessions = new SessionListener(
                players, player -> stores.load(player, caches), player -> stores.unload(player, caches), scheduler);
        server.getPluginManager().registerEvents(sessions, plugin);
        sessions.onJoin(chatter -> stores.names()
                .record(new NameRecord(
                        chatter.id(),
                        chatter.name(),
                        chatter.kind(),
                        clock.instant(),
                        settings.current().serverName())));
        sessions.onJoin(chatter -> scheduler.async(announce));
        sessions.onQuit(chatter -> scheduler.asyncLater(Duration.ofSeconds(1), announce));

        ConfiguredCommands commands =
                ConfiguredCommands.load(plugin.getDataFolder().toPath().resolve("commands.conf"));
        Replies replies = new Replies(messages);
        ChannelSuggestionsHolder holder = new ChannelSuggestionsHolder();
        ParamResolvers resolvers = ParamResolvers.withDefaults()
                .messages(CommandMessages.fromCatalogue(messages))
                .replacer(FromConfig.class, commands.replacer())
                .suggestions(LanguageSuggestions.KEY, new LanguageSuggestions(choices))
                .suggestions(ChannelCommand.CHANNELS, new ChannelSuggestions(holder))
                .suggestions(NetworkNames.KEY, new NetworkNames(roster))
                .suggestions(IgnoreCommand.MODES, new WordSuggestions(List.of("all", "chat", "pm", "mention")))
                .suggestions(
                        MacroCommand.MACROS,
                        new LiveSuggestions(
                                () -> settings.current().staff().macros().keySet()))
                .suggestions(
                        BossBarCommand.COLOURS,
                        new WordSuggestions(List.of("pink", "blue", "red", "green", "yellow", "purple", "white")))
                .suggestions(ChatGameCommand.KINDS, new WordSuggestions(List.copyOf(GameWiring.kinds())))
                .suggestions(TagCommand.TAGS, new LiveSuggestions(() -> tagIds.get()))
                .suggestions(AnnouncementsCommand.IDS, new LiveSuggestions(() -> announcementIds.get()))
                .suggestions(ColourCommand.COLOURS, new LiveSuggestions(() -> colourIds.get()))
                .suggestions(
                        ColourCommand.STYLES,
                        new WordSuggestions(Arrays.stream(Modifier.values())
                                .map(Modifier::tag)
                                .toList()));

        Core core = new Core(
                plugin,
                scheduler,
                clock,
                settings,
                messages,
                styler(),
                database,
                stores,
                network,
                players,
                roster,
                meta,
                effects,
                sessions,
                replies,
                commands,
                resolvers,
                new BukkitApiEvents(server.getPluginManager()),
                this::foundLocales);
        List<CachedMutes> punishments = settings.current().on("punishment-plugins")
                ? PunishmentPlugins.find(server, scheduler, plugin.getSLF4JLogger(), clock)
                : List.of();
        ChatWiring chat = new ChatWiring(core, PunishmentPlugins.asProviders(punishments));
        this.chat = chat;
        holder.set(() -> chat.directory().current());
        SocialWiring social = new SocialWiring(core, chat);
        ModerationWiring moderation = new ModerationWiring(core, chat, punishments);
        CosmeticWiring cosmetics = new CosmeticWiring(core, chat);
        StaffWiring staff = new StaffWiring(core, chat);
        this.staffWiring = staff;
        SurfacesWiring surfaces = new SurfacesWiring(core, chat);
        this.surfacesWiring = surfaces;
        GameWiring games = new GameWiring(core, chat);
        java.util.Optional<SnapshotWiring> snapshots = core.on("snapshots")
                ? java.util.Optional.of(new SnapshotWiring(core, chat))
                : java.util.Optional.empty();
        MenuWiring windows = new MenuWiring(core);
        this.menuWiring = windows;
        SettingsMenu settingsWindow = new SettingsMenu(
                windows.bindings(),
                windows.windows(),
                core.messages(),
                core.styler(),
                core.stores().profiles());
        windows.file(SettingsMenu.MENU, 4);
        TagMenus tagWindows = new TagMenus(
                windows.bindings(),
                windows.windows(),
                core.messages(),
                core.styler(),
                cosmetics.tags(),
                cosmetics.purchases(),
                players,
                core.replies(),
                scheduler);
        windows.file(TagMenus.CATEGORIES, 6);
        windows.file(TagMenus.SHELF, 6);
        ColourMenu colourWindow = new ColourMenu(
                windows.bindings(),
                windows.windows(),
                core.messages(),
                core.styler(),
                cosmetics.colours(),
                players,
                core.replies());
        windows.file(ColourMenu.MENU, 6);
        SocialMenus socialWindows = new SocialMenus(
                windows.bindings(),
                windows.windows(),
                core.messages(),
                core.styler(),
                social.friends(),
                social.privateMessages(),
                social.ignores(),
                chat.buffer(),
                roster,
                players,
                core.replies(),
                windows.prompt(),
                scheduler,
                () -> core.on("private-messages"),
                () -> core.on("ignore"));
        windows.file(SocialMenus.FRIENDS, 6);
        windows.file(SocialMenus.RECENT, 3);
        EmojiMenu emojiWindow = new EmojiMenu(
                windows.bindings(),
                windows.windows(),
                core.messages(),
                core.styler(),
                () -> chat.rules().emojis(),
                players);
        windows.file(EmojiMenu.MENU, 6);
        ChatEditors editors = new ChatEditors(
                windows.bindings(),
                windows.windows(),
                windows.engine(),
                core.messages(),
                core.styler(),
                windows.words(),
                windows.prompt(),
                core.folder(),
                scheduler);
        windows.file(ChatEditors.MENU, 6);
        this.settingsMenu = settingsWindow::open;
        this.tagIds = cosmetics::tagIds;
        this.announcementIds = () -> AnnouncementsCommand.ids(surfaces.bundles().current());
        this.colourIds = cosmetics::colourIds;
        this.nicks = id -> social.nicks().of(id);

        ApiService api = new ApiService(core, chat, cosmetics);
        server.getServicesManager().register(UxmChat.class, api, plugin, ServicePriority.Normal);
        ChatPlaceholders placeholders = new ChatPlaceholders(
                new ChatPlaceholders.Sources(
                        api,
                        id -> core.players()
                                .byId(id)
                                .map(chatter -> chat.chat()
                                        .activeChannel(chatter, chat.rules().channels())
                                        .displayName()),
                        id -> core.players()
                                .byId(id)
                                .flatMap(chatter -> cosmetics
                                        .tags()
                                        .shown(chatter, core.clock().millis())),
                        id -> social.nicks().of(id),
                        id -> core.stores().profiles().settingsOf(id).isOn(Toggle.PRIVATE_MESSAGES),
                        id -> core.players().byId(id).isPresent()),
                core.messages());
        this.unpublish = PlaceholderExpansions.registered(
                        ChatPlaceholders.IDENTIFIER,
                        new PlaceholderRegistry().fallback(placeholders).relational(placeholders),
                        "UXPLIMA",
                        plugin.getPluginMeta().getVersion())
                .orElse(null);

        registerCommands(core, chat, choices);
        social.registerCommands(socialWindows::openFriends);
        if (core.on("private-messages") && commands.isEnabled(RecentCommand.KEY, "recent")) {
            AnnotatedCommands.register(plugin, new RecentCommand(socialWindows::openRecent), resolvers, scheduler);
        }
        if (core.on("emojis") && commands.isEnabled(EmojiCommand.KEY, "emoji")) {
            AnnotatedCommands.register(plugin, new EmojiCommand(emojiWindow::open), resolvers, scheduler);
        }
        moderation.registerCommands();
        staff.registerCommands();
        surfaces.registerCommands();
        games.registerCommands();
        snapshots.ifPresent(SnapshotWiring::registerCommands);
        windows.readAll();
        if (core.on("editors") && commands.isEnabled(EditorCommand.KEY, "chateditor")) {
            AnnotatedCommands.register(
                    plugin,
                    new EditorCommand(
                            editors,
                            EditorKinds.channels(chat.directory()),
                            EditorKinds.tags(cosmetics.directory()),
                            EditorKinds.bundles(surfaces.bundles()),
                            EditorKinds.announcements(surfaces.bundles())),
                    resolvers,
                    scheduler);
        }
        cosmetics.registerCommands(tagWindows::open, colourWindow::open);
        core.sessions().catchUp(server.getOnlinePlayers());
    }

    private List<String> groupOrder() {
        Path file = plugin.getDataFolder().toPath().resolve(ChatFiles.FORMATS);
        if (!Files.isRegularFile(file)) {
            return List.of();
        }
        try {
            List<String> order = HoconConfig.load(file).nodeAt("group-order").getList(String.class, List.of());
            return order == null ? List.of() : order;
        } catch (org.spongepowered.configurate.serialize.SerializationException unreadable) {
            return List.of();
        }
    }

    private java.util.List<com.uxplima.uxmlib.health.HealthCheck> healthChecks() {
        return java.util.List.of();
    }

    void shutdown() {
        Runnable placeholders = unpublish;
        if (placeholders != null) {
            placeholders.run();
            unpublish = null;
        }
        MenuWiring windows = menuWiring;
        if (windows != null) {
            windows.close();
            menuWiring = null;
        }
        SurfacesWiring surfaces = surfacesWiring;
        if (surfaces != null) {
            surfaces.close();
            surfacesWiring = null;
        }
        StaffWiring staff = staffWiring;
        if (staff != null) {
            staff.close();
            staffWiring = null;
        }
        Network open = network;
        if (open != null) {
            open.close();
            network = null;
        }
        if (saveTask != null) {
            saveTask.cancel();
            saveTask = null;
        }
        saveChoices();
        store = null;
        Database closing = database;
        if (closing != null) {
            closing.close();
            database = null;
        }
    }

    private void saveChoices() {
        FilePlayerLanguages open = store;
        if (open == null || !open.dirty()) {
            return;
        }
        try {
            open.save();
        } catch (RuntimeException unwritable) {
            plugin.getSLF4JLogger().warn("Cannot write the language store.", unwritable);
        }
    }

    private void registerCommands(Core core, ChatWiring chat, LanguageChoices choices) {
        ConfiguredCommands commands = core.commands();
        ParamResolvers resolvers = core.resolvers();
        if (commands.isEnabled(AdminCommand.KEY, "uxmchat")) {
            AnnotatedCommands.register(
                    plugin,
                    new AdminCommand(
                            settings,
                            core.messages(),
                            plugin.getPluginMeta().getVersion(),
                            core.scheduler(),
                            this::healthChecks,
                            choices,
                            () -> settings.current().language().forcedLocale()),
                    resolvers,
                    core.scheduler());
        }
        if (commands.isEnabled(ChatCommand.KEY, "chat")) {
            AnnotatedCommands.register(
                    plugin,
                    new ChatCommand(
                            core.messages(),
                            choices,
                            () -> settings.current().language(),
                            player -> settingsMenu.accept(player)),
                    resolvers,
                    core.scheduler());
        }
        if (core.on("channels") && commands.isEnabled(ChannelCommand.KEY, "channel")) {
            AnnotatedCommands.register(
                    plugin,
                    new ChannelCommand(
                            chat.channels(),
                            core.players(),
                            core.replies(),
                            chat.readers(),
                            () -> chat.directory().current()),
                    resolvers,
                    core.scheduler());
            chat.registerShortcuts();
        }
        if (core.on("quotes") && commands.isEnabled(QuoteCommand.KEY, "quote")) {
            AnnotatedCommands.register(
                    plugin,
                    new QuoteCommand(
                            new Quotes(chat.chat(), chat.delivery(), chat.buffer(), core.messages(), chat::rules),
                            core.players(),
                            core.replies()),
                    resolvers,
                    core.scheduler());
            String quote = "/" + commands.entryOf(QuoteCommand.KEY, "quote").name() + " ";
            chat.delivery().afterEachLine((reader, line) -> {
                if (line.line().sender().equals(reader.id()) || !reader.hasPermission(QuoteCommand.PERMISSION)) {
                    return Component.empty();
                }
                return Component.space()
                        .append(core.messages().render(reader.audience(), ChatKeys.QUOTE_BUTTON))
                        .hoverEvent(
                                HoverEvent.showText(core.messages().render(reader.audience(), ChatKeys.QUOTE_HOVER)))
                        .clickEvent(ClickEvent.suggestCommand(
                                quote + line.line().id().value() + " "));
            });
        }
    }

    private Set<Locale> foundLocales() {
        return languages.locales();
    }

    private Languages readLanguages() {
        return Languages.load(
                plugin.getDataFolder().toPath().resolve(MESSAGES),
                settings.current().defaultLocale(),
                getClass().getClassLoader(),
                MESSAGES);
    }

    private void reportLanguageProblems() {
        for (String problem : languages.problems()) {
            plugin.getSLF4JLogger().warn(problem);
        }
    }

    private Styler styler() {
        if (styler == null) {
            styler = new Styler(loadTheme());
        }
        return styler;
    }

    private Theme loadTheme() {
        Path dataFolder = plugin.getDataFolder().toPath();
        try {
            return ThemeFiles.load(ThemeFiles.shared(dataFolder, THEME_FOLDER), ThemeFiles.own(dataFolder));
        } catch (ConfigurateException | IllegalArgumentException unreadableTheme) {
            plugin.getSLF4JLogger().warn("Cannot read theme.conf. The shipped palette is used.", unreadableTheme);
            return Theme.defaults();
        }
    }

    private MessageCatalog styledCatalog() {
        Map<Locale, Map<String, String>> entries = languages.entries();
        return styler().style(
                        languages.catalog(),
                        AllKeys.all(),
                        entries,
                        settings.current().defaultLocale());
    }

    private void reload() {
        if (messages == null) {
            return;
        }
        this.languages = readLanguages();
        reportLanguageProblems();
        styler().reload(loadTheme());
        messages.reload(styledCatalog());
        ChatWiring wired = chat;
        if (wired != null) {
            wired.reload();
        }
    }

    private void mergeShippedConfig(Path dataFolder) {
        Path file = dataFolder.resolve("config.conf");
        if (!Files.isRegularFile(file)) {
            return;
        }
        try {
            if (PluginSettings.bringUpToDate(file, getClass().getClassLoader())) {
                plugin.getSLF4JLogger()
                        .info("config.conf has the keys this release adds. Nothing you wrote changed, and the"
                                + " file as it was is in backups/.");
            }
        } catch (RuntimeException unreadable) {
            plugin.getSLF4JLogger().warn("config.conf could not be brought up to date: {}", unreadable.getMessage());
        }
    }

    private Database openDatabase() {
        StorageSettings storage = settings.current().storage();
        Database opened = storage.open(plugin.getDataFolder().toPath(), plugin.getName());
        Consumer<Database> migrate = into -> storage.migrate(
                into, MigrationResources.loadRequired(getClass().getClassLoader(), MIGRATIONS), "players");
        StorageCopy.atStart(storage, plugin.getDataFolder().toPath(), migrate, opened);
        return opened;
    }

    private void extractDefaults(Path dataFolder) {
        ChatFiles.moveFlatLayout(dataFolder)
                .forEach(note -> plugin.getSLF4JLogger().info("Files: {}", note));
        saveIfAbsent(dataFolder, "config.conf");
        mergeShippedConfig(dataFolder);
        saveIfAbsent(dataFolder, "commands.conf");
        for (String content : ChatFiles.SHIPPED) {
            saveIfAbsent(dataFolder, content);
        }
        for (String window : List.of(
                "settings",
                "emojis",
                "friends",
                "recent",
                "tag-categories",
                "tags",
                "colours",
                "editor",
                "editor-properties",
                "editor-list")) {
            saveIfAbsent(dataFolder, "menus/" + window + ".conf");
        }
        saveSharedTheme(dataFolder);
        reportCorrectedLines(
                LanguageFileUpdates.bringUpToDate(getClass().getClassLoader(), MESSAGES, dataFolder.resolve(MESSAGES)));
    }

    private void saveSharedTheme(Path dataFolder) {
        Path shared = ThemeFiles.shared(dataFolder, THEME_FOLDER);
        if (Files.isRegularFile(shared)) {
            return;
        }
        try (InputStream shipped = plugin.getResource("theme.conf")) {
            if (shipped == null) {
                return;
            }
            Path folder = shared.getParent();
            if (folder != null) {
                Files.createDirectories(folder);
            }
            Files.copy(shipped, shared);
        } catch (IOException unwritable) {
            plugin.getSLF4JLogger()
                    .warn("Cannot write the theme to {}. The shipped palette is used.", shared, unwritable);
        }
    }

    private void saveIfAbsent(Path dataFolder, String resource) {
        if (Files.isRegularFile(dataFolder.resolve(resource))) {
            return;
        }
        plugin.saveResource(resource, false);
    }

    private void reportCorrectedLines(LanguageFileUpdates.Report report) {
        if (!report.updated().isEmpty()) {
            plugin.getSLF4JLogger()
                    .info(
                            "Corrected {} language lines nobody had changed: {}",
                            report.updated().size(),
                            report.updated());
        }
    }
}
