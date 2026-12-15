package com.uxplima.chat.application.social;

import java.time.Clock;
import java.time.Duration;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

import com.uxplima.chat.application.Permissions;
import com.uxplima.chat.application.Reply;
import com.uxplima.chat.application.chat.ChatService;
import com.uxplima.chat.application.message.ChatKeys;
import com.uxplima.chat.application.message.SocialKeys;
import com.uxplima.chat.application.moderation.Mutes;
import com.uxplima.chat.application.port.AuthGate;
import com.uxplima.chat.application.port.Chatter;
import com.uxplima.chat.application.port.IgnoreStore;
import com.uxplima.chat.application.port.MailStore;
import com.uxplima.chat.application.port.NameIndex;
import com.uxplima.chat.application.port.PlayerNotices;
import com.uxplima.chat.application.text.Clicks;
import com.uxplima.chat.domain.account.NameRecord;
import com.uxplima.chat.domain.social.IgnoreMode;
import com.uxplima.chat.domain.social.Mail;
import com.uxplima.uxmlib.text.Text;

public final class MailBox {

    public static final String BYPASS_CAP = Permissions.BYPASS_MAIL_CAP;

    public record Settings(int inboxCap, int pageSize, Duration retention, String read) {}

    private final Supplier<Settings> settings;
    private final MailStore store;
    private final NameIndex names;
    private final PlayerNotices notices;
    private final PrivateText writing;
    private final Screen screen;
    private final IgnoreStore ignores;
    private final Mutes mutes;
    private final AuthGate auth;
    private final Clock clock;
    private final DateTimeFormatter when;

    public MailBox(
            Supplier<Settings> settings,
            MailStore store,
            NameIndex names,
            PlayerNotices notices,
            PrivateText writing,
            Screen screen,
            IgnoreStore ignores,
            Mutes mutes,
            AuthGate auth,
            Clock clock) {
        this.settings = Objects.requireNonNull(settings, "settings");
        this.store = Objects.requireNonNull(store, "store");
        this.names = Objects.requireNonNull(names, "names");
        this.notices = Objects.requireNonNull(notices, "notices");
        this.writing = Objects.requireNonNull(writing, "writing");
        this.screen = Objects.requireNonNull(screen, "screen");
        this.ignores = Objects.requireNonNull(ignores, "ignores");
        this.mutes = Objects.requireNonNull(mutes, "mutes");
        this.auth = Objects.requireNonNull(auth, "auth");
        this.clock = Objects.requireNonNull(clock, "clock");
        ZoneId zone = clock.getZone();
        this.when = DateTimeFormatter.ofPattern("dd.MM HH:mm").withZone(zone);
    }

    public Reply send(Chatter from, String toName, String typed) {
        if (!auth.loggedIn(from.id())) {
            return Reply.of(ChatKeys.NOT_LOGGED_IN);
        }
        Optional<Reply> muted = mutes.reply(from.id(), clock.instant());
        if (muted.isPresent()) {
            return muted.get();
        }
        ChatService.Screened screened = screen.apply(from, typed, "mail");
        if (screened.refusal().isPresent()) {
            return screened.refusal().get();
        }
        String text = screened.text();
        Optional<NameRecord> to = names.byName(toName);
        if (to.isEmpty()) {
            return Reply.of(SocialKeys.PM_NEVER_PLAYED, Text.placeholder("input", toName));
        }
        if (ignores.of(to.get().id()).hides(from.id(), IgnoreMode.PM)) {
            return Reply.of(
                    SocialKeys.PM_UNREACHABLE, Text.placeholder("to", to.get().name()));
        }
        Settings current = settings.get();
        if (current.inboxCap() > 0
                && store.count(to.get().id()) >= current.inboxCap()
                && !from.hasPermission(BYPASS_CAP)) {
            return Reply.of(
                    SocialKeys.MAIL_FULL, Text.placeholder("player", to.get().name()));
        }
        store.send(new Mail(
                UUID.randomUUID(),
                from.id(),
                from.name(),
                to.get().id(),
                writing.styled(from, text),
                clock.instant(),
                false,
                false));
        notices.tell(
                to.get().id(),
                SocialKeys.MAIL_UNREAD,
                unreadValues(store.unread(to.get().id())));
        return Reply.of(
                SocialKeys.MAIL_SENT, Text.placeholder("player", to.get().name()));
    }

    public List<Reply> read(Chatter reader, int page) {
        Settings current = settings.get();
        int total = store.count(reader.id());
        if (total == 0) {
            return List.of(Reply.of(SocialKeys.MAIL_EMPTY));
        }
        int pages = Math.max(1, (total + current.pageSize() - 1) / current.pageSize());
        int shown = Math.clamp(page, 1, pages);
        List<Reply> lines = new ArrayList<>();
        lines.add(Reply.of(
                SocialKeys.MAIL_HEADER,
                Text.placeholder("page", Integer.toString(shown)),
                Text.placeholder("pages", Integer.toString(pages))));
        for (Mail letter : store.inbox(reader.id(), shown - 1, current.pageSize())) {
            lines.add(Reply.of(
                    SocialKeys.MAIL_ENTRY,
                    Text.placeholder("when", when.format(letter.sentAt())),
                    Text.placeholder("from", letter.fromName()),
                    Text.component("message", PrivateText.draw(letter.body(), reader.bedrock()))));
        }
        store.markRead(reader.id());
        return lines;
    }

    public Reply clear(Chatter reader) {
        store.clear(reader.id());
        return Reply.of(SocialKeys.MAIL_CLEARED);
    }

    public void joined(Chatter player) {
        int unread = store.unread(player.id());
        if (unread > 0) {
            notices.tell(player.id(), SocialKeys.MAIL_UNREAD, unreadValues(unread));
        }
    }

    public int sweep() {
        return store.sweep(clock.instant().minus(settings.get().retention()));
    }

    private Map<String, String> unreadValues(int unread) {
        return Map.of(
                "count",
                Integer.toString(unread),
                "read" + Clicks.SUFFIX,
                settings.get().read());
    }
}
