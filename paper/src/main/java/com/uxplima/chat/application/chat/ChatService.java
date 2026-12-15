package com.uxplima.chat.application.chat;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.function.Supplier;

import com.uxplima.chat.application.Permissions;
import com.uxplima.chat.application.Reply;
import com.uxplima.chat.application.message.ChatKeys;
import com.uxplima.chat.application.moderation.ChatLock;
import com.uxplima.chat.application.moderation.Ladder;
import com.uxplima.chat.application.moderation.Mutes;
import com.uxplima.chat.application.port.ApiEvents;
import com.uxplima.chat.application.port.AuthGate;
import com.uxplima.chat.application.port.Chatter;
import com.uxplima.chat.application.port.MembershipStore;
import com.uxplima.chat.application.port.RulesStore;
import com.uxplima.chat.application.port.StaffNotifier;
import com.uxplima.chat.application.text.Body;
import com.uxplima.chat.application.text.ColourCodes;
import com.uxplima.chat.application.text.Insert;
import com.uxplima.chat.application.text.Polish;
import com.uxplima.chat.application.text.Worded;
import com.uxplima.chat.domain.channel.Channel;
import com.uxplima.chat.domain.channel.ChannelCatalog;
import com.uxplima.chat.domain.channel.Membership;
import com.uxplima.chat.domain.filter.Detection;
import com.uxplima.chat.domain.filter.FilterContext;
import com.uxplima.chat.domain.filter.Verdict;
import com.uxplima.chat.domain.format.Format;
import com.uxplima.chat.domain.line.ChatLine;
import com.uxplima.chat.domain.line.LineId;
import com.uxplima.uxmlib.text.Text;

public final class ChatService {

    public static final String BYPASS_SLOWMODE = Permissions.BYPASS_SLOWMODE;

    public static final String BYPASS_FILTER = Permissions.BYPASS_FILTER;
    public static final String BYPASS_RULES = Permissions.BYPASS_RULES;
    public static final String BYPASS_CHANNEL_LOCK = Permissions.BYPASS_CHANNEL_LOCK;
    public static final String BYPASS_LENGTH = Permissions.BYPASS_LENGTH;
    public static final String STAFF_FILTER = Permissions.STAFF_FILTER;

    public sealed interface Result permits Refused, Shadowed, Sent, Dropped {}

    public record Refused(Reply refusal) implements Result {}

    public record Shadowed(Prepared line) implements Result {}

    public record Sent(Prepared line, List<Chatter> readers) implements Result {}

    public record Dropped() implements Result {}

    private final Supplier<ChatRules> rules;
    private final MembershipStore memberships;
    private final Mutes mutes;
    private final AuthGate auth;
    private final ChatLock lock;
    private final RulesStore rulesStore;
    private final Readers readers;
    private final History history;
    private volatile ApiEvents api = ApiEvents.NONE;
    private final Tokens tokens;
    private final LineRenderer renderer;
    private final Supplier<Decorations> decorations;
    private final Ladder ladder;
    private final StaffNotifier staff;
    private final Clock clock;
    private final String server;
    private final Supplier<Locale> fallback;
    private final Map<String, Instant> lastLine = new ConcurrentHashMap<>();

    @SuppressWarnings("TooManyParameters")
    public ChatService(
            Supplier<ChatRules> rules,
            MembershipStore memberships,
            Mutes mutes,
            AuthGate auth,
            ChatLock lock,
            RulesStore rulesStore,
            Readers readers,
            History history,
            Tokens tokens,
            LineRenderer renderer,
            Supplier<Decorations> decorations,
            Ladder ladder,
            StaffNotifier staff,
            Clock clock,
            String server,
            Supplier<Locale> fallback) {
        this.rules = Objects.requireNonNull(rules, "rules");
        this.memberships = Objects.requireNonNull(memberships, "memberships");
        this.mutes = Objects.requireNonNull(mutes, "mutes");
        this.auth = Objects.requireNonNull(auth, "auth");
        this.lock = Objects.requireNonNull(lock, "lock");
        this.rulesStore = Objects.requireNonNull(rulesStore, "rulesStore");
        this.readers = Objects.requireNonNull(readers, "readers");
        this.history = Objects.requireNonNull(history, "history");
        this.tokens = Objects.requireNonNull(tokens, "tokens");
        this.renderer = Objects.requireNonNull(renderer, "renderer");
        this.decorations = Objects.requireNonNull(decorations, "decorations");
        this.ladder = Objects.requireNonNull(ladder, "ladder");
        this.staff = Objects.requireNonNull(staff, "staff");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.server = Objects.requireNonNull(server, "server");
        this.fallback = Objects.requireNonNull(fallback, "fallback");
    }

    public void api(ApiEvents events) {
        this.api = Objects.requireNonNull(events, "events");
    }

    public Result speak(Chatter speaker, String typed) {
        Optional<Reply> gate = gate(speaker);
        if (gate.isPresent()) {
            return new Refused(gate.get());
        }
        ChatRules current = rules.get();
        ChannelCatalog channels = current.channels();
        Optional<ChannelCatalog.Routed> marked = channels.byMarker(typed);
        if (marked.isPresent()) {
            return speakIn(speaker, marked.get().channel(), marked.get().text(), true);
        }
        String text = typed;
        for (Channel channel : channels.all()) {
            String doubled = channel.marker() + channel.marker();
            if (!channel.marker().isEmpty() && typed.startsWith(doubled)) {
                text = typed.substring(channel.marker().length());
                break;
            }
        }
        return speakIn(speaker, activeChannel(speaker, channels), text, true);
    }

    public Result speakIn(Chatter speaker, Channel channel, String typed, boolean gated) {
        if (!gated) {
            Optional<Reply> gate = gate(speaker);
            if (gate.isPresent()) {
                return new Refused(gate.get());
            }
        }
        ChatRules current = rules.get();
        Optional<Reply> refusal = channelRules(speaker, channel, typed, current);
        if (refusal.isPresent()) {
            return new Refused(refusal.get());
        }
        Instant now = clock.instant();
        String text = Polish.stretch(typed, current.stretchLimit());
        if (current.grammar()) {
            text = Polish.grammar(text);
        }
        Verdict verdict = speaker.hasPermission(BYPASS_FILTER)
                ? Verdict.clean(text)
                : current.filters()
                        .check(new FilterContext(
                                text,
                                history.ownTexts(speaker.id()),
                                history.ownTimes(speaker.id()),
                                history.othersTexts(speaker.id()),
                                channel.id().value(),
                                now));
        if (!verdict.detections().isEmpty()) {
            report(speaker, channel, text, verdict);
        }
        if (verdict.blocked()) {
            return new Refused(blocked(verdict.firstBlock()));
        }
        Optional<String> kept = api.beforeLine(speaker, channel.id().value(), verdict.text());
        if (kept.isEmpty()) {
            return new Dropped();
        }
        text = kept.get();
        history.add(speaker.id(), text, now);
        lastLine.put(key(speaker.id(), channel), now);
        Prepared prepared = prepare(speaker, channel, text, current, now);
        if (verdict.shadowed()) {
            return new Shadowed(prepared);
        }
        Readers.Place place = new Readers.Place(speaker.world(), speaker.x(), speaker.y(), speaker.z());
        return new Sent(prepared, readers.of(channel, current.channels(), speaker.id(), place, current.worlds()));
    }

    public Channel activeChannel(Chatter speaker, ChannelCatalog channels) {
        return memberships
                .membershipOf(speaker.id())
                .map(Membership::active)
                .flatMap(channels::byId)
                .orElse(channels.fallback());
    }

    static Reply blocked(Detection detection) {
        ChatKeys key =
                switch (detection.detector()) {
                    case "advert" -> ChatKeys.BLOCKED_ADVERT;
                    case "caps" -> ChatKeys.BLOCKED_CAPS;
                    case "duplicate" -> ChatKeys.BLOCKED_DUPLICATE;
                    case "flood" -> ChatKeys.BLOCKED_FLOOD;
                    case "parrot" -> ChatKeys.BLOCKED_PARROT;
                    case "phone" -> ChatKeys.BLOCKED_PHONE;
                    case "repeat" -> ChatKeys.BLOCKED_REPEAT;
                    case "spam" -> ChatKeys.BLOCKED_SPAM;
                    case "swear" -> ChatKeys.BLOCKED_SWEAR;
                    case "unicode" -> ChatKeys.BLOCKED_UNICODE;
                    case "whitespace" -> ChatKeys.BLOCKED_WHITESPACE;
                    default -> ChatKeys.BLOCKED;
                };
        return Reply.of(key, Text.placeholder("reason", detection.reason()));
    }

    public static ColourCodes.Allowed allowedCodes(Chatter speaker) {
        return new ColourCodes.Allowed(
                speaker.hasPermission(Permissions.FORMAT_COLOUR),
                speaker.hasPermission(Permissions.FORMAT_HEX),
                speaker.hasPermission(Permissions.FORMAT_DECORATION),
                speaker.hasPermission(Permissions.FORMAT_MAGIC));
    }

    private Prepared prepare(Chatter speaker, Channel channel, String text, ChatRules current, Instant now) {
        boolean newcomer = current.newcomer(speaker);
        Mentions.Found mentions = current.mentions().find(text, speaker, channel);
        if (newcomer && current.newcomerMentions() >= 0 && mentions.players().size() > current.newcomerMentions()) {
            mentions = new Mentions.Found(List.of(), Set.of(), false, false);
        }
        List<Insert> inserts = new ArrayList<>(mentions.inserts());
        inserts.addAll(current.emojis().find(text, speaker));
        inserts.addAll(tokens.find(text, speaker));
        Decorations decorated = decorations.get();
        Body body = decorated.colour(speaker, Body.of(text, inserts, allowedCodes(speaker)));
        Format format = current.formats().pick(channel, speaker.groups());
        String group = current.formats().rankedGroup(speaker.groups()).orElse("");
        Function<Locale, String> tag = decorated.tag(speaker);
        String badge = newcomer ? current.newcomerBadge() : "";
        Drawings drawings = Drawings.perLanguage(fallback.get(), locale -> {
            String source = renderer.source(
                    format,
                    speaker,
                    body,
                    new LineRenderer.Context(channel, group, tag.apply(locale), server, badge),
                    locale);
            return new Drawings.Drawn(
                    LineRenderer.draw(source, body.resolvers(), LineRenderer.JAVA),
                    LineRenderer.draw(source, body.resolvers(), LineRenderer.BEDROCK));
        });
        ChatLine line = new ChatLine(
                LineId.random(),
                speaker.id(),
                speaker.name(),
                channel.id(),
                body.plain(),
                server,
                speaker.world(),
                speaker.x(),
                speaker.y(),
                speaker.z(),
                now);
        return new Prepared(line, channel, body, drawings, mentions);
    }

    private Optional<Reply> gate(Chatter speaker) {
        if (!auth.loggedIn(speaker.id())) {
            return Optional.of(Reply.of(ChatKeys.NOT_LOGGED_IN));
        }
        Optional<Reply> muted = mutes.reply(speaker.id(), clock.instant());
        if (muted.isPresent()) {
            return muted;
        }
        if (lock.locked() && !speaker.hasPermission(ChatLock.BYPASS)) {
            return Optional.of(Reply.of(ChatKeys.LOCKED));
        }
        int version = rules.get().rulesVersion();
        if (version > 0 && rulesStore.accepted(speaker.id()) < version && !speaker.hasPermission(BYPASS_RULES)) {
            return Optional.of(Reply.of(ChatKeys.RULES_FIRST));
        }
        return Optional.empty();
    }

    private Optional<Reply> channelRules(Chatter speaker, Channel channel, String text, ChatRules current) {
        boolean mayRead = channel.readPermission().isEmpty() || speaker.hasPermission(channel.readPermission());
        if (!mayRead || (!channel.sendPermission().isEmpty() && !speaker.hasPermission(channel.sendPermission()))) {
            return Optional.of(Reply.of(ChatKeys.NO_SEND, new Worded("channel", channel.displayName())));
        }
        return channelLimits(speaker, channel, text, current);
    }

    public Optional<Reply> mayOutside(Chatter outsider, Channel channel, String text) {
        if (lock.locked()) {
            return Optional.of(Reply.of(ChatKeys.LOCKED));
        }
        Optional<Reply> muted = mutes.reply(outsider.id(), clock.instant());
        if (muted.isPresent()) {
            return muted;
        }
        Optional<Reply> limited = channelLimits(outsider, channel, text, rules.get());
        if (limited.isEmpty()) {
            lastLine.put(key(outsider.id(), channel), clock.instant());
        }
        return limited;
    }

    private Optional<Reply> channelLimits(Chatter speaker, Channel channel, String text, ChatRules current) {
        if (channel.locked() && !speaker.hasPermission(BYPASS_CHANNEL_LOCK)) {
            return Optional.of(Reply.of(ChatKeys.CHANNEL_LOCKED, new Worded("channel", channel.displayName())));
        }
        int max = channel.maxLength() > 0 ? channel.maxLength() : current.maxLength();
        if (max > 0 && text.length() > max && !speaker.hasPermission(BYPASS_LENGTH)) {
            return Optional.of(Reply.of(
                    ChatKeys.TOO_LONG,
                    Text.placeholder("length", String.valueOf(text.length())),
                    Text.placeholder("max", String.valueOf(max))));
        }
        if (speaker.hasPermission(BYPASS_SLOWMODE)) {
            return Optional.empty();
        }
        Instant now = clock.instant();
        Instant last = lastLine.get(key(speaker.id(), channel));
        Duration pause = channel.slowmode();
        boolean newcomer = current.newcomer(speaker);
        if (newcomer && current.newcomerSlowmode().compareTo(pause) > 0) {
            pause = current.newcomerSlowmode();
        }
        if (last != null && !pause.isZero() && last.plus(pause).isAfter(now)) {
            return Optional.of(Reply.of(
                    newcomer ? ChatKeys.NEWCOMER_WAIT : ChatKeys.SLOWMODE,
                    Text.placeholder("time", Durations.left(now, last.plus(pause)))));
        }
        return Optional.empty();
    }

    public Optional<Reply> mayAct(Chatter speaker, Channel channel, String text) {
        Optional<Reply> gate = gate(speaker);
        if (gate.isPresent()) {
            return gate;
        }
        Optional<Reply> refusal = channelRules(speaker, channel, text, rules.get());
        if (refusal.isEmpty()) {
            lastLine.put(key(speaker.id(), channel), clock.instant());
        }
        return refusal;
    }

    public record Screened(Optional<Reply> refusal, String text) {}

    public Screened screen(Chatter speaker, String typed, String where) {
        if (speaker.hasPermission(BYPASS_FILTER)) {
            return new Screened(Optional.empty(), typed);
        }
        Instant now = clock.instant();
        Verdict verdict = rules.get()
                .filters()
                .check(new FilterContext(
                        typed,
                        history.ownTexts(speaker.id()),
                        history.ownTimes(speaker.id()),
                        history.othersTexts(speaker.id()),
                        where,
                        now));
        if (!verdict.detections().isEmpty()) {
            report(speaker, where, typed, verdict);
        }
        if (verdict.blocked() || verdict.shadowed()) {
            Reply refusal = verdict.blocked()
                    ? blocked(verdict.firstBlock())
                    : Reply.of(ChatKeys.BLOCKED, Text.placeholder("reason", ""));
            return new Screened(Optional.of(refusal), typed);
        }
        history.add(speaker.id(), verdict.text(), now);
        return new Screened(Optional.empty(), verdict.text());
    }

    public Optional<Reply> look(Chatter speaker, String typed, String where) {
        if (speaker.hasPermission(BYPASS_FILTER)) {
            return Optional.empty();
        }
        Verdict verdict = rules.get()
                .filters()
                .check(new FilterContext(typed, List.of(), List.of(), List.of(), where, clock.instant()));
        if (verdict.blocked()) {
            return Optional.of(blocked(verdict.firstBlock()));
        }
        if (verdict.shadowed() || !verdict.text().equals(typed)) {
            return Optional.of(Reply.of(ChatKeys.SURFACE_FILTERED));
        }
        return Optional.empty();
    }

    private void report(Chatter speaker, Channel channel, String text, Verdict verdict) {
        report(speaker, channel.id().value(), text, verdict);
    }

    private void report(Chatter speaker, String where, String text, Verdict verdict) {
        ladder.add(speaker.id(), verdict.points());
        if (verdict.notifiesStaff()) {
            String detectors = String.join(
                    ", ", verdict.detections().stream().map(Detection::detector).toList());
            staff.notify(
                    STAFF_FILTER,
                    ChatKeys.STAFF_FILTER,
                    Map.of("player", speaker.name(), "channel", where, "detector", detectors, "text", text));
        }
    }

    public void forget(UUID player) {
        history.forget(player);
        lastLine.keySet().removeIf(key -> key.startsWith(player + "/"));
    }

    private static String key(UUID player, Channel channel) {
        return player + "/" + channel.id().value();
    }
}
