package com.uxplima.chat.application.social;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

import net.kyori.adventure.text.Component;

import com.uxplima.chat.application.Permissions;
import com.uxplima.chat.application.Reply;
import com.uxplima.chat.application.chat.ChatService;
import com.uxplima.chat.application.chat.Durations;
import com.uxplima.chat.application.chat.KeptLines;
import com.uxplima.chat.application.message.ChatKeys;
import com.uxplima.chat.application.message.SocialKeys;
import com.uxplima.chat.application.moderation.Mutes;
import com.uxplima.chat.application.port.ApiEvents;
import com.uxplima.chat.application.port.AuthGate;
import com.uxplima.chat.application.port.Chatter;
import com.uxplima.chat.application.port.FriendStore;
import com.uxplima.chat.application.port.IgnoreStore;
import com.uxplima.chat.application.port.MailStore;
import com.uxplima.chat.application.port.NameIndex;
import com.uxplima.chat.application.port.Online;
import com.uxplima.chat.application.port.PrivateRoute;
import com.uxplima.chat.application.port.Roster;
import com.uxplima.chat.application.port.SettingsStore;
import com.uxplima.chat.application.port.Timers;
import com.uxplima.chat.domain.account.NameRecord;
import com.uxplima.chat.domain.settings.PlayerSettings;
import com.uxplima.chat.domain.settings.Toggle;
import com.uxplima.chat.domain.social.IgnoreMode;
import com.uxplima.chat.domain.social.Mail;
import com.uxplima.chat.protocol.PrivateAnswer;
import com.uxplima.chat.protocol.PrivateMessage;
import com.uxplima.uxmlib.text.Text;
import com.uxplima.uxmlib.text.message.Messages;

public final class PrivateMessages {

    public static final String BYPASS_TOGGLE = Permissions.BYPASS_PM_TOGGLE;

    public static final String BYPASS_COOLDOWN = Permissions.BYPASS_PM_COOLDOWN;
    public static final String SEE_VANISHED = Permissions.SEE_VANISHED;
    public static final String SPY = Permissions.SPY_PM;

    public record Settings(int maxLength, Duration cooldown, int queueCap) {}

    public static final Duration ANSWER_WAIT = Duration.ofSeconds(3);

    private record Waiting(Chatter sender, String toName, String text, String styled) {}

    private enum Admission {
        IN,
        IGNORED,
        OFF,
        FRIENDS_ONLY
    }

    private final Supplier<Settings> settings;
    private final Online online;
    private final Roster roster;
    private final NameIndex names;
    private final SettingsStore playerSettings;
    private final IgnoreStore ignores;
    private final FriendStore friends;
    private final MailStore mail;
    private final Mutes mutes;
    private final AuthGate auth;
    private final PrivateText writing;
    private final Screen screen;
    private final Messages messages;
    private final PrivateRoute route;
    private final Timers timers;
    private final Clock clock;
    private final String server;
    private volatile ApiEvents api = ApiEvents.NONE;
    private final Map<UUID, String> partners = new ConcurrentHashMap<>();
    private final Map<UUID, Instant> lastSent = new ConcurrentHashMap<>();
    private final Map<UUID, Waiting> waiting = new ConcurrentHashMap<>();

    @SuppressWarnings("TooManyParameters")
    public PrivateMessages(
            Supplier<Settings> settings,
            Online online,
            Roster roster,
            NameIndex names,
            SettingsStore playerSettings,
            IgnoreStore ignores,
            FriendStore friends,
            MailStore mail,
            Mutes mutes,
            AuthGate auth,
            PrivateText writing,
            Screen screen,
            Messages messages,
            PrivateRoute route,
            Timers timers,
            Clock clock,
            String server) {
        this.settings = Objects.requireNonNull(settings, "settings");
        this.online = Objects.requireNonNull(online, "online");
        this.roster = Objects.requireNonNull(roster, "roster");
        this.names = Objects.requireNonNull(names, "names");
        this.playerSettings = Objects.requireNonNull(playerSettings, "playerSettings");
        this.ignores = Objects.requireNonNull(ignores, "ignores");
        this.friends = Objects.requireNonNull(friends, "friends");
        this.mail = Objects.requireNonNull(mail, "mail");
        this.mutes = Objects.requireNonNull(mutes, "mutes");
        this.auth = Objects.requireNonNull(auth, "auth");
        this.writing = Objects.requireNonNull(writing, "writing");
        this.screen = Objects.requireNonNull(screen, "screen");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.route = Objects.requireNonNull(route, "route");
        this.timers = Objects.requireNonNull(timers, "timers");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.server = Objects.requireNonNull(server, "server");
    }

    public void api(ApiEvents events) {
        this.api = Objects.requireNonNull(events, "events");
    }

    public void send(Chatter sender, String toName, String typed) {
        Optional<Reply> refused = gate(sender, typed);
        if (refused.isPresent()) {
            tell(sender, refused.get());
            return;
        }
        ChatService.Screened screened = screen.apply(sender, typed, "pm");
        if (screened.refusal().isPresent()) {
            tell(sender, screened.refusal().get());
            return;
        }
        String text = screened.text();
        if (toName.equalsIgnoreCase(sender.name())) {
            tell(sender, Reply.of(SocialKeys.PM_SELF));
            return;
        }
        String styled = writing.styled(sender, text);
        Optional<Chatter> here = online.byName(toName).filter(reader -> visibleTo(sender, reader.vanished()));
        if (here.isPresent()) {
            deliverHere(sender.id(), sender.name(), sender.displayName(), here.get(), styled, bypasses(sender))
                    .ifPresentOrElse(refusal -> tell(sender, refusal), () -> {
                        sent(sender, here.get().name(), here.get().displayName(), styled);
                        api.privateMessage(sender, here.get().name(), text);
                    });
            return;
        }
        Optional<Roster.Entry> elsewhere = roster.byName(toName)
                .filter(entry -> !entry.server().equals(server))
                .filter(entry -> visibleTo(sender, entry.vanished()));
        if (elsewhere.isPresent()) {
            Roster.Entry entry = elsewhere.get();
            UUID id = UUID.randomUUID();
            waiting.put(id, new Waiting(sender, entry.name(), text, styled));
            partners.put(sender.id(), entry.name());
            route.send(
                    entry.server(),
                    new PrivateMessage(
                            id,
                            sender.id(),
                            sender.name(),
                            sender.displayName(),
                            entry.name(),
                            text,
                            styled,
                            bypasses(sender)));
            timers.later(ANSWER_WAIT, () -> arrived(id, entry.name()));
            return;
        }
        queue(sender, toName, styled);
    }

    public void reply(Chatter sender, String text) {
        String partner = partners.get(sender.id());
        if (partner == null) {
            tell(sender, Reply.of(SocialKeys.PM_NOBODY_TO_REPLY));
            return;
        }
        send(sender, partner, text);
    }

    public Optional<String> partnerOf(UUID player) {
        return Optional.ofNullable(partners.get(player));
    }

    public void receive(PrivateMessage message, String origin) {
        Optional<Chatter> reader = online.byName(message.toName());
        if (reader.isEmpty()) {
            route.answer(origin, new PrivateAnswer(message.id(), message.from(), message.toName(), "refused", ""));
            return;
        }
        Optional<Reply> refused = deliverHere(
                message.from(),
                message.fromName(),
                message.fromDisplay(),
                reader.get(),
                message.styledBody(),
                message.bypass());
        String name = reader.get().name();
        if (refused.isEmpty()) {
            route.answer(origin, new PrivateAnswer(message.id(), message.from(), name, "in", ""));
            return;
        }
        String reply = playerSettings.settingsOf(reader.get().id()).dndReply();
        boolean away = refused.get().key() == SocialKeys.PM_AWAY;
        route.answer(
                origin,
                new PrivateAnswer(message.id(), message.from(), name, away ? "away" : "refused", away ? reply : ""));
    }

    public void answered(PrivateAnswer answer) {
        if (answer.kind().equals("in")) {
            arrived(answer.id(), answer.toName());
            return;
        }
        waiting.remove(answer.id());
        online.byId(answer.sender())
                .ifPresent(chatter -> tell(
                        chatter,
                        answer.kind().equals("away")
                                ? Reply.of(
                                        SocialKeys.PM_AWAY,
                                        Text.placeholder("to", answer.toName()),
                                        Text.placeholder("reply", answer.text()))
                                : Reply.of(SocialKeys.PM_UNREACHABLE, Text.placeholder("to", answer.toName()))));
    }

    private void arrived(UUID id, String toName) {
        Waiting sent = waiting.remove(id);
        if (sent == null) {
            return;
        }
        sent(sent.sender(), toName, Text.serialize(Component.text(toName)), sent.styled());
        api.privateMessage(sent.sender(), toName, sent.text());
    }

    public void deliverQueued(Chatter reader) {
        for (Mail waiting : mail.takeQueued(reader.id())) {
            if (admit(waiting.from(), reader, false) != Admission.IN) {
                continue;
            }
            KeptLines.send(
                    messages,
                    reader,
                    SocialKeys.PM_QUEUED_LINE,
                    Text.placeholder("from", waiting.fromName()),
                    Text.component("message", PrivateText.draw(waiting.body(), reader.bedrock())));
            partners.put(reader.id(), waiting.fromName());
        }
    }

    public void forget(UUID player) {
        partners.remove(player);
        lastSent.remove(player);
        waiting.values().removeIf(left -> left.sender().id().equals(player));
    }

    private Optional<Reply> gate(Chatter sender, String text) {
        if (!auth.loggedIn(sender.id())) {
            return Optional.of(Reply.of(ChatKeys.NOT_LOGGED_IN));
        }
        Instant now = clock.instant();
        Optional<Reply> muted = mutes.reply(sender.id(), now);
        if (muted.isPresent()) {
            return muted;
        }
        Settings current = settings.get();
        int length = text.codePointCount(0, text.length());
        if (current.maxLength() > 0
                && length > current.maxLength()
                && !sender.hasPermission(ChatService.BYPASS_LENGTH)) {
            return Optional.of(Reply.of(
                    SocialKeys.PM_TOO_LONG,
                    Text.placeholder("length", Integer.toString(length)),
                    Text.placeholder("max", Integer.toString(current.maxLength()))));
        }
        if (!current.cooldown().isZero() && !sender.hasPermission(BYPASS_COOLDOWN)) {
            Instant last = lastSent.get(sender.id());
            if (last != null && last.plus(current.cooldown()).isAfter(now)) {
                return Optional.of(Reply.of(
                        SocialKeys.PM_COOLDOWN,
                        Text.placeholder("time", Durations.left(now, last.plus(current.cooldown())))));
            }
            lastSent.put(sender.id(), now);
        }
        return Optional.empty();
    }

    private Optional<Reply> deliverHere(
            UUID from, String fromName, String fromDisplay, Chatter reader, String styled, boolean bypass) {
        Admission admission = admit(from, reader, bypass);
        switch (admission) {
            case IGNORED -> {
                return Optional.of(Reply.of(SocialKeys.PM_UNREACHABLE, Text.placeholder("to", reader.name())));
            }
            case FRIENDS_ONLY -> {
                return Optional.of(Reply.of(SocialKeys.PM_FRIENDS_ONLY, Text.placeholder("to", reader.name())));
            }
            case OFF -> {
                String away = playerSettings.settingsOf(reader.id()).dndReply();
                return Optional.of(
                        away.isBlank()
                                ? Reply.of(SocialKeys.PM_UNREACHABLE, Text.placeholder("to", reader.name()))
                                : Reply.of(
                                        SocialKeys.PM_AWAY,
                                        Text.placeholder("to", reader.name()),
                                        Text.placeholder("reply", away)));
            }
            case IN -> {
                Component drawn = PrivateText.draw(styled, reader.bedrock());
                KeptLines.send(
                        messages,
                        reader,
                        SocialKeys.PM_FROM,
                        Text.parsed("from", fromDisplay),
                        Text.component("message", drawn));
                partners.put(reader.id(), fromName);
                spy(from, fromName, reader.id(), reader.name(), drawn);
                return Optional.empty();
            }
        }
        throw new IllegalStateException("unhandled admission " + admission);
    }

    private Admission admit(UUID from, Chatter reader, boolean bypass) {
        if (ignores.of(reader.id()).hides(from, IgnoreMode.PM)) {
            return Admission.IGNORED;
        }
        PlayerSettings readerSettings = playerSettings.settingsOf(reader.id());
        if (!readerSettings.isOn(Toggle.PRIVATE_MESSAGES) && !bypass) {
            return Admission.OFF;
        }
        if (!readerSettings.isOn(Toggle.STRANGER_MESSAGES) && !bypass && !friends.friends(reader.id(), from)) {
            return Admission.FRIENDS_ONLY;
        }
        return Admission.IN;
    }

    private void sent(Chatter sender, String toName, String toDisplay, String styled) {
        KeptLines.send(
                messages,
                sender,
                SocialKeys.PM_TO,
                Text.parsed("to", toDisplay),
                Text.component("message", PrivateText.draw(styled, sender.bedrock())));
        partners.put(sender.id(), toName);
    }

    private void queue(Chatter sender, String toName, String styled) {
        Optional<NameRecord> known = names.byName(toName);
        if (known.isEmpty()) {
            tell(sender, Reply.of(SocialKeys.PM_NEVER_PLAYED, Text.placeholder("input", toName)));
            return;
        }
        NameRecord record = known.get();
        Settings current = settings.get();
        if (current.queueCap() <= 0) {
            tell(sender, Reply.of(SocialKeys.PM_UNREACHABLE, Text.placeholder("to", record.name())));
            return;
        }
        if (mail.queued(record.id()) >= current.queueCap()) {
            tell(sender, Reply.of(SocialKeys.PM_QUEUE_FULL, Text.placeholder("to", record.name())));
            return;
        }
        mail.send(new Mail(
                UUID.randomUUID(), sender.id(), sender.name(), record.id(), styled, clock.instant(), false, true));
        tell(sender, Reply.of(SocialKeys.PM_QUEUED, Text.placeholder("to", record.name())));
        partners.put(sender.id(), record.name());
    }

    private void spy(UUID from, String fromName, UUID to, String toName, Component drawn) {
        for (Chatter spy : online.all()) {
            if (spy.id().equals(from) || spy.id().equals(to) || !spy.hasPermission(SPY)) {
                continue;
            }
            if (!playerSettings.settingsOf(spy.id()).isOn(Toggle.SPY)) {
                continue;
            }
            KeptLines.send(
                    messages,
                    spy,
                    SocialKeys.PM_SPY,
                    Text.placeholder("from", fromName),
                    Text.placeholder("to", toName),
                    Text.component("message", drawn));
        }
    }

    private static boolean visibleTo(Chatter sender, boolean vanished) {
        return !vanished || sender.hasPermission(SEE_VANISHED);
    }

    private static boolean bypasses(Chatter sender) {
        return sender.hasPermission(BYPASS_TOGGLE);
    }

    private void tell(Chatter chatter, Reply reply) {
        messages.send(chatter.audience(), reply.key(), reply.valuesFor(messages, chatter.audience()));
    }
}
