package com.uxplima.chat.bootstrap;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

import com.uxplima.chat.adapter.inbound.command.ColourCommand;
import com.uxplima.chat.adapter.inbound.command.TagCommand;
import com.uxplima.chat.adapter.outbound.config.ChatFiles;
import com.uxplima.chat.adapter.outbound.config.ChoiceEffectsFile;
import com.uxplima.chat.adapter.outbound.config.ColoursFile;
import com.uxplima.chat.adapter.outbound.config.TagsFile;
import com.uxplima.chat.adapter.outbound.legacy.LegacyImport;
import com.uxplima.chat.adapter.outbound.paper.KnownServerPlayers;
import com.uxplima.chat.adapter.outbound.paper.PaperChoiceMoments;
import com.uxplima.chat.adapter.outbound.paper.PaperTagPurchases;
import com.uxplima.chat.adapter.outbound.paper.TagSurfaces;
import com.uxplima.chat.application.cosmetic.Colours;
import com.uxplima.chat.application.cosmetic.CosmeticDecorations;
import com.uxplima.chat.application.cosmetic.TagDirectory;
import com.uxplima.chat.application.cosmetic.Tags;
import com.uxplima.chat.application.port.ChoiceMoments;
import com.uxplima.chat.application.port.ChoiceMoments.Moment;
import com.uxplima.chat.application.social.Screen;
import com.uxplima.chat.domain.colour.ColourCatalog;
import com.uxplima.chat.domain.colour.ColourPreset;
import com.uxplima.chat.protocol.SimpleMessage;
import com.uxplima.chat.protocol.Topics;
import com.uxplima.uxmlib.command.annotation.AnnotatedCommands;
import com.uxplima.uxmlib.condition.currency.Currencies;
import com.uxplima.uxmlib.condition.currency.Currency;
import com.uxplima.uxmlib.condition.currency.CurrencyBuilder;
import com.uxplima.uxmlib.condition.currency.CurrencyFile;
import com.uxplima.uxmlib.condition.currency.CurrencyRegistry;
import com.uxplima.uxmlib.condition.currency.Items;
import com.uxplima.uxmlib.condition.currency.MoneyText;
import com.uxplima.uxmlib.condition.currency.ServerConsole;
import com.uxplima.uxmlib.condition.currency.ServerPlaceholderReader;
import com.uxplima.uxmlib.condition.wallet.ServerEconomyProviders;
import com.uxplima.uxmlib.config.HoconConfig;
import com.uxplima.uxmlib.scheduler.OnlinePlayers;

final class CosmeticWiring {

    private static final Duration SURFACE_PERIOD = Duration.ofSeconds(1);

    private final Core core;
    private final TagDirectory directory;
    private final Tags tags;
    private final Colours colours;
    private final PaperTagPurchases purchases;
    private volatile TagsFile.Read tagsFile;
    private volatile ColoursFile.Read coloursFile;
    private volatile Map<Moment, List<String>> moments;

    CosmeticWiring(Core core, ChatWiring chat) {
        this.core = Objects.requireNonNull(core, "core");
        Objects.requireNonNull(chat, "chat");
        var stores = core.stores();
        var scheduler = core.scheduler();
        this.tagsFile = TagsFile.read(HoconConfig.load(core.folder().resolve(ChatFiles.TAGS)));
        this.coloursFile = readColours();
        this.moments = readMoments();
        ChoiceMoments choiceMoments = new PaperChoiceMoments(core.effects(), () -> moments);
        this.directory = new TagDirectory(
                stores.tags(),
                () -> tagsFile.parts(),
                () -> core.network().publish(Topics.INVALIDATE, new SimpleMessage("tag", "", "", "")));
        HoconConfig currencyFile = HoconConfig.load(core.folder().resolve(ChatFiles.CURRENCIES));
        List<Currency> built = CurrencyBuilder.build(
                CurrencyFile.read(currencyFile, "uxmChat"),
                Items.ofServer(),
                OnlinePlayers.ofServer(),
                scheduler,
                new ServerEconomyProviders(System.getLogger("uxmChat")),
                new ServerPlaceholderReader(scheduler),
                new ServerConsole(scheduler),
                new KnownServerPlayers(),
                System.getLogger("uxmChat"));
        Currencies currencies = new CurrencyRegistry(built);
        this.purchases = new PaperTagPurchases(
                core.plugin().getServer(),
                currencies,
                MoneyText.read(currencyFile),
                core.messages(),
                core.effects(),
                core.logger());
        Screen screen = core.on("filters") ? chat.chat()::screen : Screen.NONE;
        this.tags = new Tags(
                directory,
                stores.tagProfiles(),
                purchases,
                screen,
                chat.staff(),
                () -> tagsFile.playerMade(),
                choiceMoments);
        this.colours = new Colours(() -> coloursFile.catalog(), stores.colours(), choiceMoments);
        if (core.on("tags")) {
            core.sessions().onJoin(tags::lapse);
        }
        if (core.on("colours")) {
            core.sessions().onJoin(colours::lapse);
        }
        chat.decorate(new CosmeticDecorations(
                core.on("tags") ? Optional.of(tags) : Optional.empty(),
                core.on("colours") ? Optional.of(colours) : Optional.empty(),
                core.clock(),
                core.words()));

        core.network().on(Topics.INVALIDATE, frame -> {
            if (SimpleMessage.decode(frame.payload()).kind().equals("tag")) {
                scheduler.async(directory::reload);
            }
        });
        scheduler.async(() -> {
            LegacyImport legacy = new LegacyImport(
                    Objects.requireNonNull(core.folder().getParent(), "plugins folder"), core.folder(), core.logger());
            if (core.on("tags")) {
                legacy.tags(stores.tags(), stores.tagProfiles(), importOnly());
            }
            if (core.on("colours")) {
                legacy.colours(stores.colours());
                this.coloursFile = readColours();
            }
            directory.reload();
        });
        if (core.on("tags")) {
            HoconConfig file = HoconConfig.load(core.folder().resolve(ChatFiles.TAGS));
            TagSurfaces surfaces = new TagSurfaces(
                    core.plugin().getServer(),
                    scheduler,
                    core.players(),
                    tags,
                    () -> file.getBoolean("surfaces.tab-list", true),
                    () -> file.getBoolean("surfaces.display-name", false),
                    core.messages());
            scheduler.asyncTimer(
                    SURFACE_PERIOD,
                    SURFACE_PERIOD,
                    handle -> surfaces.refreshAll(core.clock().millis()));
            core.sessions().onQuit(chatter -> surfaces.forget(chatter.id()));
        }
        core.settings().afterReload(this::reload);
    }

    void reload() {
        this.tagsFile = TagsFile.read(HoconConfig.load(core.folder().resolve(ChatFiles.TAGS)));
        this.coloursFile = readColours();
        this.moments = readMoments();
        core.scheduler().async(directory::reload);
    }

    List<String> problems() {
        List<String> all = new ArrayList<>(tagsFile.problems());
        all.addAll(coloursFile.problems());
        return all;
    }

    Collection<String> tagIds() {
        return directory.current().tags().keySet().stream()
                .map(id -> id.value())
                .toList();
    }

    Collection<String> colourIds() {
        ColourCatalog catalog = coloursFile.catalog();
        List<String> ids = new ArrayList<>(catalog.presets().keySet());
        ids.addAll(catalog.named().keySet());
        return ids;
    }

    void registerCommands(
            java.util.function.Consumer<org.bukkit.entity.Player> tagMenu,
            java.util.function.Consumer<org.bukkit.entity.Player> colourMenu) {
        var commands = core.commands();
        if (core.on("tags") && commands.isEnabled(TagCommand.KEY, "tag")) {
            AnnotatedCommands.register(
                    core.plugin(),
                    new TagCommand(
                            tags,
                            purchases,
                            core.players(),
                            core.stores().names(),
                            core.replies(),
                            core.scheduler(),
                            tagMenu),
                    core.resolvers(),
                    core.scheduler());
        }
        if (core.on("colours") && commands.isEnabled(ColourCommand.KEY, "chatcolor")) {
            AnnotatedCommands.register(
                    core.plugin(),
                    new ColourCommand(colours, core.players(), core.replies(), colourMenu),
                    core.resolvers(),
                    core.scheduler());
        }
    }

    TagDirectory directory() {
        return directory;
    }

    PaperTagPurchases purchases() {
        return purchases;
    }

    Tags tags() {
        return tags;
    }

    Colours colours() {
        return colours;
    }

    private Set<String> importOnly() {
        HoconConfig file = HoconConfig.load(core.folder().resolve(ChatFiles.TAGS));
        return Set.copyOf(file.getList("import.only", String.class));
    }

    private Map<Moment, List<String>> readMoments() {
        Map<Moment, List<String>> all = new EnumMap<>(Moment.class);
        all.putAll(ChoiceEffectsFile.tags(HoconConfig.load(core.folder().resolve(ChatFiles.TAGS))));
        all.putAll(ChoiceEffectsFile.colours(HoconConfig.load(core.folder().resolve(ChatFiles.COLOURS))));
        return Map.copyOf(all);
    }

    private ColoursFile.Read readColours() {
        ColoursFile.Read main = ColoursFile.read(HoconConfig.load(core.folder().resolve(ChatFiles.COLOURS)));
        Path imported = core.folder().resolve(ChatFiles.COLOURS_IMPORTED);
        if (!Files.isRegularFile(imported)) {
            return main;
        }
        ColoursFile.Read extra = ColoursFile.read(HoconConfig.load(imported));
        Map<String, ColourPreset> presets = new LinkedHashMap<>(extra.catalog().presets());
        presets.putAll(main.catalog().presets());
        List<String> problems = new ArrayList<>(main.problems());
        problems.addAll(extra.problems());
        ColourCatalog merged = new ColourCatalog(
                presets, main.catalog().named(), main.catalog().groupDefaults());
        return new ColoursFile.Read(merged, problems);
    }
}
