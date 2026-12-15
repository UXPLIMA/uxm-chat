package com.uxplima.chat.bootstrap;

import java.time.Duration;
import java.util.Objects;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;

import com.uxplima.chat.adapter.inbound.command.BossBarCommand;
import com.uxplima.chat.adapter.inbound.command.BroadcastCommand;
import com.uxplima.chat.adapter.inbound.command.ChatDeleteCommand;
import com.uxplima.chat.adapter.inbound.command.ChatLockCommand;
import com.uxplima.chat.adapter.inbound.command.ChatLogCommand;
import com.uxplima.chat.adapter.inbound.command.ClearChatCommand;
import com.uxplima.chat.adapter.inbound.command.HelpOpCommand;
import com.uxplima.chat.adapter.inbound.command.MacroCommand;
import com.uxplima.chat.adapter.inbound.command.PollCommand;
import com.uxplima.chat.adapter.inbound.command.RulesCommand;
import com.uxplima.chat.adapter.inbound.command.StaffListCommand;
import com.uxplima.chat.adapter.inbound.command.VoteCommand;
import com.uxplima.chat.adapter.inbound.listener.SpyListener;
import com.uxplima.chat.adapter.outbound.PluginSettings;
import com.uxplima.chat.adapter.outbound.network.BusControl;
import com.uxplima.chat.adapter.outbound.paper.PacketChatScreens;
import com.uxplima.chat.adapter.outbound.paper.PaperTimers;
import com.uxplima.chat.application.chat.ChatService;
import com.uxplima.chat.application.message.StaffKeys;
import com.uxplima.chat.application.port.ChatScreens;
import com.uxplima.chat.application.port.Chatter;
import com.uxplima.chat.application.staff.Audit;
import com.uxplima.chat.application.staff.ChatControl;
import com.uxplima.chat.application.staff.ChatLogView;
import com.uxplima.chat.application.staff.HelpOp;
import com.uxplima.chat.application.staff.Polls;
import com.uxplima.chat.application.staff.RulesGate;
import com.uxplima.uxmlib.command.annotation.AnnotatedCommands;
import com.uxplima.uxmlib.command.annotation.ConfiguredCommands;

final class StaffWiring {

    private final Core core;
    private final ChatWiring chat;
    private final Audit audit;
    private final ChatControl control;
    private final HelpOp helpOp;
    private final Polls polls;
    private final RulesGate rules;
    private final ChatLogView log;
    private final ChatScreens screens;

    StaffWiring(Core core, ChatWiring chat) {
        this.core = Objects.requireNonNull(core, "core");
        this.chat = Objects.requireNonNull(chat, "chat");
        var scheduler = core.scheduler();
        var stores = core.stores();
        ConfiguredCommands commands = core.commands();
        this.audit = new Audit(stores.audit(), core.clock(), scheduler::async);
        audit.api(core.api());
        BusControl bus = new BusControl(core.network());
        this.screens = PacketChatScreens.install(
                core.plugin(), scheduler, () -> core.settings().current().signed());
        this.control = new ChatControl(
                core.players(), core.messages(), chat.lock(), chat.buffer(), chat.backlog(), bus, audit, screens);
        bus.listen(control, scheduler);
        this.helpOp = new HelpOp(chat.staff(), () -> staff().helpopCooldown(), core.clock(), core.server());
        String vote = "/" + commands.entryOf(VoteCommand.KEY, "vote").name();
        this.polls = new Polls(core.players(), core.messages(), new PaperTimers(scheduler), audit, () -> vote);
        String accept = "/" + commands.entryOf(RulesCommand.KEY, "rules").name() + " "
                + commands.entryOf(ConfiguredCommands.branchKey(RulesCommand.KEY, "accept"), "accept")
                        .name();
        this.rules = new RulesGate(
                stores.profiles(), () -> core.settings().current().rulesVersion(), () -> staff().rules(), () -> accept);
        this.log = new ChatLogView(stores.chatLog(), stores.audit(), core.clock());

        String delete =
                "/" + commands.entryOf(ChatDeleteCommand.KEY, "chatdelete").name() + " ";
        if (core.on("staff-delete")) {
            chat.delivery().afterEachLine((reader, line) -> {
                if (!reader.hasPermission(ChatControl.DELETE)) {
                    return Component.empty();
                }
                return Component.space()
                        .append(core.messages().render(reader.audience(), StaffKeys.DELETE_BUTTON))
                        .hoverEvent(
                                HoverEvent.showText(core.messages().render(reader.audience(), StaffKeys.DELETE_HOVER)))
                        .clickEvent(
                                ClickEvent.runCommand(delete + line.line().id().value()));
            });
        }
        core.sessions().onQuit(chatter -> helpOp.forget(chatter.id()));
        if (core.on("spies")) {
            core.plugin()
                    .getServer()
                    .getPluginManager()
                    .registerEvents(
                            new SpyListener(
                                    core.players(),
                                    stores.profiles(),
                                    core.messages(),
                                    chat.chat(),
                                    () -> staff().secretCommands(),
                                    () -> staff().filterSurfaces()),
                            core.plugin());
        }
        scheduler.asyncTimer(Duration.ofMinutes(11), Duration.ofDays(1), handle -> {
            try {
                stores.audit()
                        .sweep(core.clock()
                                .instant()
                                .minus(Duration.ofDays(
                                        Math.max(1, core.settings().current().retentionDays()))));
            } catch (RuntimeException failed) {
                core.logger().warn("Cannot sweep old staff actions", failed);
            }
        });
    }

    void registerCommands() {
        ConfiguredCommands commands = core.commands();
        var plugin = core.plugin();
        var resolvers = core.resolvers();
        var scheduler = core.scheduler();
        var replies = core.replies();
        var players = core.players();
        if (core.on("helpop") && commands.isEnabled(HelpOpCommand.KEY, "helpop")) {
            AnnotatedCommands.register(plugin, new HelpOpCommand(helpOp, players, replies), resolvers, scheduler);
        }
        if (core.on("staff-list") && commands.isEnabled(StaffListCommand.KEY, "stafflist")) {
            AnnotatedCommands.register(
                    plugin, new StaffListCommand(core.roster(), core.messages()), resolvers, scheduler);
        }
        if (commands.isEnabled(BroadcastCommand.KEY, "broadcast")) {
            AnnotatedCommands.register(plugin, new BroadcastCommand(control), resolvers, scheduler);
        }
        if (commands.isEnabled(ClearChatCommand.KEY, "clearchat")) {
            AnnotatedCommands.register(plugin, new ClearChatCommand(control, players, replies), resolvers, scheduler);
        }
        if (commands.isEnabled(ChatLockCommand.KEY, "chatlock")) {
            AnnotatedCommands.register(plugin, new ChatLockCommand(control), resolvers, scheduler);
        }
        if (commands.isEnabled(ChatDeleteCommand.KEY, "chatdelete")) {
            AnnotatedCommands.register(plugin, new ChatDeleteCommand(control, replies), resolvers, scheduler);
        }
        if (core.on("polls")) {
            if (commands.isEnabled(PollCommand.KEY, "poll")) {
                AnnotatedCommands.register(plugin, new PollCommand(polls, replies), resolvers, scheduler);
            }
            if (commands.isEnabled(VoteCommand.KEY, "vote")) {
                AnnotatedCommands.register(plugin, new VoteCommand(polls, players, replies), resolvers, scheduler);
            }
        }
        if (core.on("rules") && commands.isEnabled(RulesCommand.KEY, "rules")) {
            AnnotatedCommands.register(plugin, new RulesCommand(rules, players, replies), resolvers, scheduler);
        }
        if (core.on("macros") && commands.isEnabled(MacroCommand.KEY, "macro")) {
            AnnotatedCommands.register(
                    plugin,
                    new MacroCommand(() -> staff().macros(), players, replies, this::say),
                    resolvers,
                    scheduler);
        }
        if (commands.isEnabled(BossBarCommand.KEY, "bossbar")) {
            AnnotatedCommands.register(plugin, new BossBarCommand(replies, scheduler), resolvers, scheduler);
        }
        if (core.on("chat-log") && commands.isEnabled(ChatLogCommand.KEY, "chatlog")) {
            AnnotatedCommands.register(
                    plugin, new ChatLogCommand(log, core.stores().names(), replies, scheduler), resolvers, scheduler);
        }
    }

    Audit audit() {
        return audit;
    }

    private void say(Chatter speaker, String text) {
        switch (chat.chat().speak(speaker, text)) {
            case ChatService.Refused refused ->
                core.messages()
                        .send(
                                speaker.audience(),
                                refused.refusal().key(),
                                refused.refusal().valuesFor(core.messages(), speaker.audience()));
            case ChatService.Dropped dropped -> {}
            case ChatService.Shadowed shadowed -> chat.delivery().sendShadowed(speaker, shadowed.line());
            case ChatService.Sent sent -> {
                chat.delivery().send(sent.line(), sent.readers());
                chat.delivery().after(speaker, sent.line(), sent.readers());
            }
        }
    }

    private PluginSettings.Staff staff() {
        return core.settings().current().staff();
    }

    void close() {
        if (screens instanceof PacketChatScreens installed) {
            installed.uninstall();
        }
    }
}
