package com.uxplima.chat.bootstrap;

import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.chat.adapter.inbound.command.AnnouncementsCommand;
import com.uxplima.chat.adapter.inbound.command.CustomCommandRegistrar;
import com.uxplima.chat.adapter.inbound.command.MeCommand;
import com.uxplima.chat.adapter.inbound.command.StaffListCommand;
import com.uxplima.chat.adapter.inbound.listener.ServerEventListener;
import com.uxplima.chat.adapter.outbound.config.AnnouncementsFile;
import com.uxplima.chat.adapter.outbound.config.ChatFiles;
import com.uxplima.chat.adapter.outbound.config.CustomCommandsFile;
import com.uxplima.chat.adapter.outbound.config.EventsFile;
import com.uxplima.chat.adapter.outbound.paper.PacketBubbles;
import com.uxplima.chat.adapter.outbound.paper.PaperConditions;
import com.uxplima.chat.adapter.outbound.paper.PaperTimers;
import com.uxplima.chat.adapter.outbound.paper.PapiPlaceholders;
import com.uxplima.chat.application.Reply;
import com.uxplima.chat.application.announce.Announcer;
import com.uxplima.chat.application.announce.BundleDirectory;
import com.uxplima.chat.application.chat.ChatRules;
import com.uxplima.chat.application.chat.ChatService;
import com.uxplima.chat.application.chat.Readers;
import com.uxplima.chat.application.custom.CustomCommands;
import com.uxplima.chat.application.events.Departures;
import com.uxplima.chat.application.events.EventBook;
import com.uxplima.chat.application.events.NetworkRoutes;
import com.uxplima.chat.application.message.SocialKeys;
import com.uxplima.chat.application.port.Chatter;
import com.uxplima.chat.domain.channel.Channel;
import com.uxplima.chat.protocol.RouteMessage;
import com.uxplima.chat.protocol.SimpleMessage;
import com.uxplima.chat.protocol.Topics;
import com.uxplima.uxmlib.command.annotation.AnnotatedCommands;
import com.uxplima.uxmlib.config.HoconConfig;
import com.uxplima.uxmlib.text.Text;

final class SurfacesWiring {

    private static final Duration TICK = Duration.ofSeconds(5);

    private final Core core;
    private final ChatWiring chat;
    private final BundleDirectory bundles;
    private volatile EventBook events;
    private Optional<PacketBubbles> bubbles = Optional.empty();
    private Optional<Announcer> announcer = Optional.empty();

    SurfacesWiring(Core core, ChatWiring chat) {
        this.core = Objects.requireNonNull(core, "core");
        this.chat = Objects.requireNonNull(chat, "chat");
        var scheduler = core.scheduler();
        this.bundles = new BundleDirectory(
                core.stores().bundles(),
                () -> AnnouncementsFile.read(HoconConfig.load(core.folder().resolve(ChatFiles.ANNOUNCEMENTS)))
                        .bundles(),
                () -> core.network().publish(Topics.INVALIDATE, new SimpleMessage("bundle", "", "", "")));
        this.events = EventsFile.read(HoconConfig.load(core.folder().resolve(ChatFiles.EVENTS)));
        if (core.on("announcements")) {
            Announcer announcer = new Announcer(
                    bundles::current,
                    core.players(),
                    core.messages(),
                    core.stores().profiles(),
                    new PapiPlaceholders(),
                    () -> core.settings().current().announcements(),
                    new PaperTimers(scheduler),
                    core.clock());
            this.announcer = Optional.of(announcer);
            scheduler.async(bundles::reload);
            scheduler.asyncTimer(TICK, TICK, handle -> announcer.tick());
            core.sessions().onQuit(chatter -> announcer.forget(chatter.id()));
            core.network().on(Topics.INVALIDATE, frame -> {
                if (SimpleMessage.decode(frame.payload()).kind().equals("bundle")) {
                    scheduler.async(bundles::reload);
                }
            });
        }
        if (core.on("events")) {
            core.plugin()
                    .getServer()
                    .getPluginManager()
                    .registerEvents(
                            new ServerEventListener(
                                    core.players(),
                                    core.stores().profiles(),
                                    core.messages(),
                                    () -> events,
                                    core.api()),
                            core.plugin());
        }
        if (core.on("network-events")) {
            wireRoutes();
        }
        if (core.on("bubbles")) {
            this.bubbles = PacketBubbles.install(
                    core.plugin(),
                    scheduler,
                    core.stores().profiles(),
                    core.messages(),
                    () -> core.settings().current().bubbles());
            bubbles.ifPresent(chat.observers()::add);
        }
        core.settings().afterReload(() -> {
            this.events = EventsFile.read(HoconConfig.load(core.folder().resolve(ChatFiles.EVENTS)));
            scheduler.async(bundles::reload);
        });
    }

    void close() {
        bubbles.ifPresent(PacketBubbles::uninstall);
    }

    private void wireRoutes() {
        var backlog = chat.backlog();
        Departures departures = new Departures(core.clock());
        core.sessions().onQuit(departures::left);
        NetworkRoutes routes = new NetworkRoutes(
                core.players(),
                core.stores().profiles(),
                core.messages(),
                () -> events,
                core::server,
                said -> core.network().publish(Topics.ROUTE, said.encode()),
                departures,
                new PaperTimers(core.scheduler()),
                chat.staff(),
                PluginModule.STAFF,
                StaffListCommand.SEE_VANISHED,
                (player, from, until, max) -> backlog.readableBy(player, from, until, max)
                        .forEach(line -> chat.delivery().send(line, List.of(player))),
                core.api(),
                core.clock());
        core.network().on(Topics.ROUTE, frame -> routes.heard(RouteMessage.decode(frame.payload())));
    }

    BundleDirectory bundles() {
        return bundles;
    }

    void registerCommands() {
        if (core.on("custom-commands")) {
            CustomCommandsFile.Read read =
                    CustomCommandsFile.read(HoconConfig.load(core.folder().resolve(ChatFiles.CUSTOM_COMMANDS)));
            read.problems().forEach(problem -> core.logger().warn(problem));
            CustomCommands commands = new CustomCommands(
                    new PaperConditions(core.plugin().getServer(), core.effects(), core.logger()), core.clock());
            new CustomCommandRegistrar(commands, core.players(), core.messages(), core.scheduler())
                    .register(core.plugin(), read.commands());
            core.sessions().onQuit(chatter -> commands.forget(chatter.id()));
        }
        if (announcer.isPresent() && core.commands().isEnabled(AnnouncementsCommand.KEY, "announcements")) {
            AnnotatedCommands.register(
                    core.plugin(),
                    new AnnouncementsCommand(
                            bundles,
                            announcer.get(),
                            core.messages(),
                            player -> core.players().byId(player.getUniqueId())),
                    core.resolvers(),
                    core.scheduler());
        }
        if (core.on("me") && core.commands().isEnabled(MeCommand.KEY, "me")) {
            AnnotatedCommands.register(
                    core.plugin(), new MeCommand(core.players(), this::act), core.resolvers(), core.scheduler());
        }
    }

    private void act(Chatter speaker, String action) {
        ChatRules rules = chat.rules();
        Channel channel = chat.chat().activeChannel(speaker, rules.channels());
        Optional<Reply> refused = chat.chat().mayAct(speaker, channel, action);
        if (refused.isPresent()) {
            tell(speaker, refused.get());
            return;
        }
        ChatService.Screened screened =
                chat.chat().screen(speaker, action, channel.id().value());
        if (screened.refusal().isPresent()) {
            tell(speaker, screened.refusal().get());
            return;
        }
        Readers.Place place = new Readers.Place(speaker.world(), speaker.x(), speaker.y(), speaker.z());
        List<Chatter> readers = chat.readers().of(channel, rules.channels(), speaker.id(), place, rules.worlds());
        for (Chatter reader : readers) {
            core.messages()
                    .send(
                            reader.audience(),
                            SocialKeys.ME,
                            Text.parsed("display", speaker.displayName()),
                            Text.placeholder("action", screened.text()));
        }
    }

    private void tell(Chatter speaker, Reply reply) {
        core.messages().send(speaker.audience(), reply.key(), reply.valuesFor(core.messages(), speaker.audience()));
    }
}
