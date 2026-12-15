package com.uxplima.chat.application.social;

import java.time.Clock;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

import com.uxplima.chat.application.Reply;
import com.uxplima.chat.application.message.SocialKeys;
import com.uxplima.chat.application.port.Chatter;
import com.uxplima.chat.application.port.FriendStore;
import com.uxplima.chat.application.port.NameIndex;
import com.uxplima.chat.application.port.PlayerNotices;
import com.uxplima.chat.application.port.Roster;
import com.uxplima.chat.application.port.Timers;
import com.uxplima.chat.application.text.Clicks;
import com.uxplima.chat.domain.account.NameRecord;
import com.uxplima.chat.domain.social.FriendRequest;
import com.uxplima.chat.domain.social.Friendship;
import com.uxplima.uxmlib.text.Text;

public final class Friends {

    public record Settings(int cap, Duration requestLifetime, String accept, String deny) {}

    private static final Duration SWITCH_GRACE = Duration.ofSeconds(10);

    private final Supplier<Settings> settings;
    private final FriendStore store;
    private final NameIndex names;
    private final Roster roster;
    private final PlayerNotices notices;
    private final Timers timers;
    private final Clock clock;

    @SuppressWarnings("TooManyParameters")
    public Friends(
            Supplier<Settings> settings,
            FriendStore store,
            NameIndex names,
            Roster roster,
            PlayerNotices notices,
            Timers timers,
            Clock clock) {
        this.settings = Objects.requireNonNull(settings, "settings");
        this.store = Objects.requireNonNull(store, "store");
        this.names = Objects.requireNonNull(names, "names");
        this.roster = Objects.requireNonNull(roster, "roster");
        this.notices = Objects.requireNonNull(notices, "notices");
        this.timers = Objects.requireNonNull(timers, "timers");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public Reply request(Chatter from, String targetName) {
        Optional<NameRecord> target = names.byName(targetName);
        if (target.isEmpty()) {
            return Reply.of(SocialKeys.PM_NEVER_PLAYED, Text.placeholder("input", targetName));
        }
        NameRecord to = target.get();
        if (to.id().equals(from.id())) {
            return Reply.of(SocialKeys.FRIEND_SELF);
        }
        if (store.friends(from.id(), to.id())) {
            return Reply.of(SocialKeys.FRIEND_ALREADY, Text.placeholder("player", to.name()));
        }
        if (live(store.request(to.id(), from.id())).isPresent()) {
            return befriend(from, to);
        }
        Optional<Reply> full = full(from.id(), to);
        if (full.isPresent()) {
            return full.get();
        }
        if (live(store.request(from.id(), to.id())).isPresent()) {
            return Reply.of(SocialKeys.FRIEND_REQUEST_ALREADY, Text.placeholder("player", to.name()));
        }
        store.request(new FriendRequest(from.id(), to.id(), clock.instant()));
        Settings current = settings.get();
        notices.tell(
                to.id(),
                SocialKeys.FRIEND_REQUEST_GOT,
                Map.of(
                        "player",
                        from.name(),
                        "accept" + Clicks.SUFFIX,
                        current.accept() + " " + from.name(),
                        "deny" + Clicks.SUFFIX,
                        current.deny() + " " + from.name()));
        return Reply.of(SocialKeys.FRIEND_REQUEST_SENT, Text.placeholder("player", to.name()));
    }

    public Reply accept(Chatter player, String fromName) {
        Optional<NameRecord> from = names.byName(fromName);
        if (from.isEmpty() || live(store.request(from.get().id(), player.id())).isEmpty()) {
            return Reply.of(SocialKeys.FRIEND_NO_REQUEST, Text.placeholder("player", fromName));
        }
        return befriend(player, from.get());
    }

    public Reply deny(Chatter player, String fromName) {
        Optional<NameRecord> from = names.byName(fromName);
        if (from.isEmpty() || store.request(from.get().id(), player.id()).isEmpty()) {
            return Reply.of(SocialKeys.FRIEND_NO_REQUEST, Text.placeholder("player", fromName));
        }
        store.dropRequest(from.get().id(), player.id());
        return Reply.of(
                SocialKeys.FRIEND_DENIED, Text.placeholder("player", from.get().name()));
    }

    public Reply remove(Chatter player, String friendName) {
        Optional<NameRecord> friend = names.byName(friendName);
        if (friend.isEmpty() || !store.friends(player.id(), friend.get().id())) {
            return Reply.of(SocialKeys.FRIEND_NOT, Text.placeholder("player", friendName));
        }
        store.unfriend(player.id(), friend.get().id());
        notices.tell(friend.get().id(), SocialKeys.FRIEND_REMOVED, Map.of("player", player.name()));
        return Reply.of(
                SocialKeys.FRIEND_REMOVED,
                Text.placeholder("player", friend.get().name()));
    }

    public Reply favourite(Chatter player, String friendName) {
        Optional<NameRecord> friend = names.byName(friendName);
        Optional<Friendship> friendship = friend.flatMap(record -> store.friendsOf(player.id()).stream()
                .filter(held -> held.friend().equals(record.id()))
                .findFirst());
        if (friend.isEmpty() || friendship.isEmpty()) {
            return Reply.of(SocialKeys.FRIEND_NOT, Text.placeholder("player", friendName));
        }
        boolean now = !friendship.get().favourite();
        store.favourite(player.id(), friend.get().id(), now);
        return Reply.of(
                now ? SocialKeys.FRIEND_FAVOURITE : SocialKeys.FRIEND_UNFAVOURITE,
                Text.placeholder("player", friend.get().name()));
    }

    public List<Line> list(UUID player) {
        List<Line> lines = new ArrayList<>();
        for (Friendship friendship : store.friendsOf(player)) {
            String name = names.byId(friendship.friend()).map(NameRecord::name).orElse("?");
            Optional<Roster.Entry> where = roster.byId(friendship.friend()).filter(entry -> !entry.vanished());
            lines.add(new Line(friendship.friend(), name, friendship.favourite(), where.map(Roster.Entry::server)));
        }
        lines.sort(Comparator.comparing((Line line) -> !line.favourite())
                .thenComparing(line -> line.server().isEmpty())
                .thenComparing(Line::name, String.CASE_INSENSITIVE_ORDER));
        return lines;
    }

    public record Line(UUID id, String name, boolean favourite, Optional<String> server) {}

    public List<String> requests(UUID player) {
        return store.requestsTo(player).stream()
                .filter(request ->
                        !request.expired(clock.instant(), settings.get().requestLifetime()))
                .map(request -> names.byId(request.from()).map(NameRecord::name).orElse("?"))
                .toList();
    }

    public void joined(Chatter player, boolean vanished) {
        if (vanished || roster.listedElsewhere(player.id())) {
            return;
        }
        for (UUID friend : store.friendOf(player.id())) {
            notices.tell(friend, SocialKeys.FRIEND_JOINED, Map.of("player", player.name()));
        }
    }

    public void left(UUID player, String name, boolean vanished) {
        if (vanished) {
            return;
        }
        timers.later(SWITCH_GRACE, () -> {
            if (roster.byId(player).isPresent()) {
                return;
            }
            for (UUID friend : store.friendOf(player)) {
                notices.tell(friend, SocialKeys.FRIEND_LEFT, Map.of("player", name));
            }
        });
    }

    private Reply befriend(Chatter player, NameRecord other) {
        Optional<Reply> full = full(player.id(), other);
        if (full.isPresent()) {
            return full.get();
        }
        store.befriend(player.id(), other.id());
        notices.tell(other.id(), SocialKeys.FRIEND_ADDED, Map.of("player", player.name()));
        return Reply.of(SocialKeys.FRIEND_ADDED, Text.placeholder("player", other.name()));
    }

    private Optional<Reply> full(UUID player, NameRecord other) {
        int cap = settings.get().cap();
        if (cap <= 0) {
            return Optional.empty();
        }
        if (store.friendsOf(player).size() >= cap) {
            return Optional.of(Reply.of(SocialKeys.FRIEND_CAP, Text.placeholder("max", Integer.toString(cap))));
        }
        if (store.friendsOf(other.id()).size() >= cap) {
            return Optional.of(Reply.of(SocialKeys.FRIEND_THEIR_CAP, Text.placeholder("player", other.name())));
        }
        return Optional.empty();
    }

    private Optional<FriendRequest> live(Optional<FriendRequest> request) {
        return request.filter(
                held -> !held.expired(clock.instant(), settings.get().requestLifetime()));
    }
}
