package com.uxplima.chat.bootstrap;

import java.time.Duration;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

import com.uxplima.chat.adapter.inbound.command.MailCommand;
import com.uxplima.chat.adapter.inbound.command.MeCommand;
import com.uxplima.chat.adapter.inbound.command.MessageCommand;
import com.uxplima.chat.adapter.inbound.command.MuteCommand;
import com.uxplima.chat.adapter.inbound.command.ReplyCommand;
import com.uxplima.chat.adapter.inbound.command.TagCommand;
import com.uxplima.chat.adapter.inbound.command.UnmuteCommand;
import com.uxplima.chat.adapter.inbound.listener.CommandFilterListener;
import com.uxplima.chat.adapter.outbound.PluginSettings;
import com.uxplima.chat.adapter.outbound.ai.OpenRouterJudge;
import com.uxplima.chat.adapter.outbound.paper.CachedMutes;
import com.uxplima.chat.adapter.outbound.storage.SqlMutes;
import com.uxplima.chat.application.moderation.AiReview;
import com.uxplima.chat.application.moderation.AutoReplies;
import com.uxplima.chat.application.moderation.MuteService;
import com.uxplima.chat.application.moderation.Mutes;
import com.uxplima.chat.protocol.SimpleMessage;
import com.uxplima.chat.protocol.Topics;
import com.uxplima.uxmlib.command.annotation.AnnotatedCommands;
import com.uxplima.uxmlib.command.annotation.ConfiguredCommands;

final class ModerationWiring {

    private static final Duration REFRESH = Duration.ofSeconds(20);

    private final Core core;
    private final MuteService mutes;
    private final Mutes source;

    ModerationWiring(Core core, ChatWiring chat, List<CachedMutes> punishments) {
        this.core = Objects.requireNonNull(core, "core");
        var scheduler = core.scheduler();
        this.source = chat.mutes();
        this.mutes = new MuteService(chat.mutes(), core.stores().names(), chat.notices(), chat.staff());
        SqlMutes own = core.stores().mutes();
        own.onChange(change -> core.network()
                .publish(
                        Topics.INVALIDATE,
                        new SimpleMessage(
                                "mute",
                                change.player().toString(),
                                change.muted() ? Long.toString(change.until()) : "",
                                change.reason())));
        core.network().on(Topics.INVALIDATE, frame -> {
            SimpleMessage told = SimpleMessage.decode(frame.payload());
            if (!told.kind().equals("mute")) {
                return;
            }
            UUID player = UUID.fromString(told.subject());
            if (core.players().byId(player).isPresent()) {
                boolean muted = !told.text().isEmpty();
                own.heard(new SqlMutes.Change(player, muted, muted ? Long.parseLong(told.text()) : 0, told.extra()));
            }
        });
        if (!punishments.isEmpty()) {
            core.logger().info("Mutes come from {}", chat.mutes().source());
            core.sessions()
                    .onJoin(chatter ->
                            scheduler.async(() -> punishments.forEach(provider -> provider.refresh(chatter.id()))));
            core.sessions().onQuit(chatter -> punishments.forEach(provider -> provider.forget(chatter.id())));
            scheduler.asyncTimer(
                    REFRESH,
                    REFRESH,
                    handle -> core.players()
                            .all()
                            .forEach(chatter -> punishments.forEach(provider -> provider.refresh(chatter.id()))));
        }
        if (core.on("auto-replies")) {
            AutoReplies replies =
                    new AutoReplies(() -> chat.filters().autoReplies(), core.players(), core.messages(), core.clock());
            chat.observers().add(replies);
            core.sessions().onQuit(chatter -> replies.forget(chatter.id()));
        }
        if (core.on("filters")) {
            core.plugin()
                    .getServer()
                    .getPluginManager()
                    .registerEvents(
                            new CommandFilterListener(
                                    core.players(),
                                    chat.chat(),
                                    core.messages(),
                                    () -> chat.filters().commands(),
                                    screensItself(core.commands())),
                            core.plugin());
        }
        if (core.on("ai") && core.settings().current().ai().on()) {
            OpenRouterJudge judge = new OpenRouterJudge(
                    () -> {
                        PluginSettings.Ai ai = ai();
                        return new OpenRouterJudge.Settings(ai.apiKey(), ai.model(), ai.rules());
                    },
                    core.logger());
            chat.observers()
                    .add(new AiReview(
                            () -> new AiReview.Settings(ai().perMinute(), ai().points(), ai().minLength()),
                            judge,
                            chat.ladder(),
                            chat.staff(),
                            scheduler::async,
                            core.clock()));
            core.logger().info("The AI review asks {}", ai().model());
        }
    }

    void registerCommands() {
        var commands = core.commands();
        if (!core.on("mutes")) {
            return;
        }
        if (!source.ownIsActive()) {
            core.logger().info("/mute and /unmute are left to {}", source.source());
            return;
        }
        if (commands.isEnabled(MuteCommand.KEY, "mute")) {
            AnnotatedCommands.register(
                    core.plugin(),
                    new MuteCommand(mutes, core.replies(), core.scheduler()),
                    core.resolvers(),
                    core.scheduler());
        }
        if (commands.isEnabled(UnmuteCommand.KEY, "unmute")) {
            AnnotatedCommands.register(
                    core.plugin(),
                    new UnmuteCommand(mutes, core.replies(), core.scheduler()),
                    core.resolvers(),
                    core.scheduler());
        }
    }

    private PluginSettings.Ai ai() {
        return core.settings().current().ai();
    }

    private static Set<String> screensItself(ConfiguredCommands commands) {
        Set<String> labels = new HashSet<>();
        for (String key :
                List.of(MessageCommand.KEY, ReplyCommand.KEY, MeCommand.KEY, MailCommand.KEY, TagCommand.KEY)) {
            ConfiguredCommands.Entry entry = commands.entryOf(key, key);
            if (entry.enabled()) {
                labels.add(entry.name().toLowerCase(Locale.ROOT));
                entry.aliases().forEach(alias -> labels.add(alias.toLowerCase(Locale.ROOT)));
            }
        }
        return labels;
    }
}
