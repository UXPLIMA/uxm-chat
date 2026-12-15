package com.uxplima.chat.bootstrap;

import java.time.Duration;
import java.util.Objects;
import java.util.UUID;

import com.uxplima.chat.adapter.inbound.command.ConversationCommand;
import com.uxplima.chat.adapter.inbound.command.FriendCommand;
import com.uxplima.chat.adapter.inbound.command.IgnoreCommand;
import com.uxplima.chat.adapter.inbound.command.MailCommand;
import com.uxplima.chat.adapter.inbound.command.MessageCommand;
import com.uxplima.chat.adapter.inbound.command.NickCommand;
import com.uxplima.chat.adapter.inbound.command.QuickReplyCommand;
import com.uxplima.chat.adapter.inbound.command.ReplyCommand;
import com.uxplima.chat.adapter.inbound.command.UnignoreCommand;
import com.uxplima.chat.adapter.outbound.PluginSettings;
import com.uxplima.chat.adapter.outbound.network.BusPlayerNotices;
import com.uxplima.chat.adapter.outbound.network.BusPrivateRoute;
import com.uxplima.chat.adapter.outbound.paper.PaperTimers;
import com.uxplima.chat.application.social.Conversations;
import com.uxplima.chat.application.social.Friends;
import com.uxplima.chat.application.social.Ignores;
import com.uxplima.chat.application.social.MailBox;
import com.uxplima.chat.application.social.Nicks;
import com.uxplima.chat.application.social.PrivateMessages;
import com.uxplima.chat.application.social.PrivateText;
import com.uxplima.chat.application.social.QuickReplies;
import com.uxplima.chat.application.social.Screen;
import com.uxplima.chat.protocol.SimpleMessage;
import com.uxplima.chat.protocol.Topics;
import com.uxplima.uxmlib.command.annotation.AnnotatedCommands;
import com.uxplima.uxmlib.command.annotation.ConfiguredCommands;

final class SocialWiring {

    private final Core core;
    private final PrivateMessages messages;
    private final Conversations conversations = new Conversations();
    private final Ignores ignores;
    private final Friends friends;
    private final MailBox mail;
    private final QuickReplies quick;
    private final Nicks nicks;

    SocialWiring(Core core, ChatWiring chat) {
        this.core = Objects.requireNonNull(core, "core");
        var stores = core.stores();
        var scheduler = core.scheduler();
        ConfiguredCommands commands = core.commands();
        BusPlayerNotices notices = chat.notices();
        BusPrivateRoute route = new BusPrivateRoute(core.network());
        Screen screen = core.on("filters") ? chat.chat()::screen : Screen.NONE;
        PrivateText writing = new PrivateText(() -> chat.rules().emojis(), chat.tokens(), chat.decorations());
        this.messages = new PrivateMessages(
                () -> {
                    PluginSettings.Social social = social();
                    return new PrivateMessages.Settings(social.pmMaxLength(), social.pmCooldown(), social.pmQueueCap());
                },
                core.players(),
                core.roster(),
                stores.names(),
                stores.profiles(),
                stores.ignores(),
                stores.friends(),
                stores.mail(),
                chat.mutes(),
                chat.auth(),
                writing,
                screen,
                core.messages(),
                route,
                new PaperTimers(scheduler),
                core.clock(),
                core.server());
        messages.api(core.api());
        route.listen(messages, scheduler);
        this.ignores = new Ignores(stores.ignores(), stores.names(), core.players());
        stores.friends()
                .onChange((pair, friends) -> core.network()
                        .publish(
                                Topics.INVALIDATE,
                                new SimpleMessage(
                                        "friends",
                                        pair[0].toString(),
                                        pair[1].toString(),
                                        friends ? "add" : "remove")));
        core.network().on(Topics.INVALIDATE, frame -> {
            SimpleMessage told = SimpleMessage.decode(frame.payload());
            if (told.kind().equals("friends")) {
                stores.friends()
                        .heard(
                                UUID.fromString(told.subject()),
                                UUID.fromString(told.text()),
                                told.extra().equals("add"));
            }
        });
        String accept = line(commands, FriendCommand.KEY, "friend", "accept");
        String deny = line(commands, FriendCommand.KEY, "friend", "deny");
        this.friends = new Friends(
                () -> new Friends.Settings(social().friendCap(), social().friendRequestLifetime(), accept, deny),
                stores.friends(),
                stores.names(),
                core.roster(),
                notices,
                new PaperTimers(scheduler),
                core.clock());
        String read = line(commands, MailCommand.KEY, "mail", "read");
        this.mail = new MailBox(
                () -> new MailBox.Settings(
                        social().mailInboxCap(), social().mailPageSize(), social().mailRetention(), read),
                stores.mail(),
                stores.names(),
                notices,
                writing,
                screen,
                stores.ignores(),
                chat.mutes(),
                chat.auth(),
                core.clock());
        this.quick = new QuickReplies(stores.quickReplies(), messages, () -> social().quickReplyCap());
        this.nicks = new Nicks(
                () -> new Nicks.Settings(
                        social().nickMin(), social().nickMax(), social().nickPattern(), social().nickBlocked()),
                stores.nicks(),
                stores.names(),
                core.players());

        chat.divert((speaker, typed) -> conversations
                .partnerOf(speaker.id())
                .map(partner -> {
                    scheduler.async(() -> messages.send(speaker, partner, typed));
                    return true;
                })
                .orElse(false));
        core.sessions()
                .onJoin(chatter -> scheduler.async(() -> {
                    if (core.on("private-messages")) {
                        messages.deliverQueued(chatter);
                    }
                    if (core.on("mail")) {
                        mail.joined(chatter);
                    }
                    if (core.on("friends")) {
                        friends.joined(chatter, chatter.vanished());
                    }
                }));
        core.sessions().onQuit(chatter -> {
            messages.forget(chatter.id());
            conversations.forget(chatter.id());
            if (core.on("friends")) {
                friends.left(chatter.id(), chatter.name(), chatter.vanished());
            }
        });
        if (core.on("mail")) {
            scheduler.asyncTimer(Duration.ofMinutes(7), Duration.ofDays(1), handle -> sweepMail());
        }
    }

    Friends friends() {
        return friends;
    }

    PrivateMessages privateMessages() {
        return messages;
    }

    Ignores ignores() {
        return ignores;
    }

    Nicks nicks() {
        return nicks;
    }

    void registerCommands(java.util.function.Consumer<org.bukkit.entity.Player> friendsMenu) {
        ConfiguredCommands commands = core.commands();
        var resolvers = core.resolvers();
        var plugin = core.plugin();
        var scheduler = core.scheduler();
        var players = core.players();
        var replies = core.replies();
        if (core.on("private-messages")) {
            if (commands.isEnabled(MessageCommand.KEY, "msg")) {
                AnnotatedCommands.register(
                        plugin, new MessageCommand(messages, players, scheduler), resolvers, scheduler);
            }
            if (commands.isEnabled(ReplyCommand.KEY, "reply")) {
                AnnotatedCommands.register(
                        plugin, new ReplyCommand(messages, players, scheduler), resolvers, scheduler);
            }
            if (commands.isEnabled(ConversationCommand.KEY, "conversation")) {
                AnnotatedCommands.register(
                        plugin, new ConversationCommand(conversations, replies), resolvers, scheduler);
            }
            if (commands.isEnabled(QuickReplyCommand.KEY, "quickreply")) {
                AnnotatedCommands.register(
                        plugin, new QuickReplyCommand(quick, players, replies, scheduler), resolvers, scheduler);
            }
        }
        if (core.on("ignore")) {
            if (commands.isEnabled(IgnoreCommand.KEY, "ignore")) {
                AnnotatedCommands.register(
                        plugin, new IgnoreCommand(ignores, players, replies, scheduler), resolvers, scheduler);
            }
            if (commands.isEnabled(UnignoreCommand.KEY, "unignore")) {
                AnnotatedCommands.register(
                        plugin, new UnignoreCommand(ignores, players, replies, scheduler), resolvers, scheduler);
            }
        }
        if (core.on("friends") && commands.isEnabled(FriendCommand.KEY, "friend")) {
            AnnotatedCommands.register(
                    plugin, new FriendCommand(friends, players, replies, scheduler, friendsMenu), resolvers, scheduler);
        }
        if (core.on("mail") && commands.isEnabled(MailCommand.KEY, "mail")) {
            AnnotatedCommands.register(
                    plugin, new MailCommand(mail, players, replies, scheduler), resolvers, scheduler);
        }
        if (core.on("nicks") && commands.isEnabled(NickCommand.KEY, "nick")) {
            AnnotatedCommands.register(
                    plugin, new NickCommand(nicks, players, replies, scheduler), resolvers, scheduler);
        }
    }

    private PluginSettings.Social social() {
        return core.settings().current().social();
    }

    private void sweepMail() {
        try {
            int gone = mail.sweep();
            if (gone > 0) {
                core.logger().info("Removed {} letters past their retention", gone);
            }
        } catch (RuntimeException failed) {
            core.logger().warn("Cannot sweep old mail", failed);
        }
    }

    private static String line(ConfiguredCommands commands, String key, String fallback, String branch) {
        return "/" + commands.entryOf(key, fallback).name() + " "
                + commands.entryOf(ConfiguredCommands.branchKey(key, branch), branch)
                        .name();
    }
}
