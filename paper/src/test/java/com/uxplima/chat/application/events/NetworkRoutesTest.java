package com.uxplima.chat.application.events;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;

import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;

import com.uxplima.chat.application.Permissions;
import com.uxplima.chat.application.port.ApiEvents;
import com.uxplima.chat.application.port.Chatter;
import com.uxplima.chat.application.port.Online;
import com.uxplima.chat.application.port.SettingsStore;
import com.uxplima.chat.domain.account.AccountKind;
import com.uxplima.chat.domain.settings.PlayerSettings;
import com.uxplima.chat.protocol.RouteMessage;
import com.uxplima.uxmlib.text.message.LocaleSource;
import com.uxplima.uxmlib.text.message.MessageCatalog;
import com.uxplima.uxmlib.text.message.Messages;
import org.junit.jupiter.api.Test;

class NetworkRoutesTest {

    private static final String HERE = "lobby";
    private static final String STAFF = Permissions.STAFF;
    private static final String SEE_VANISHED = Permissions.STAFFLIST_VANISHED;
    private static final UUID ALEX = UUID.fromString("00000000-0000-0000-0000-00000000000a");
    private static final UUID SAM = UUID.fromString("00000000-0000-0000-0000-00000000000b");

    private record Player(
            UUID id, String name, List<String> groups, boolean vanished, Set<String> perms, List<String> read)
            implements Chatter, Audience {

        static Player of(UUID id, String name, List<String> groups, boolean vanished, String... perms) {
            return new Player(id, name, groups, vanished, Set.of(perms), new ArrayList<>());
        }

        @Override
        public void sendMessage(Component message) {
            read.add(PlainTextComponentSerializer.plainText().serialize(message));
        }

        @Override
        public String displayName() {
            return name;
        }

        @Override
        public AccountKind kind() {
            return AccountKind.PREMIUM;
        }

        @Override
        public String world() {
            return "world";
        }

        @Override
        public double x() {
            return 0;
        }

        @Override
        public double y() {
            return 0;
        }

        @Override
        public double z() {
            return 0;
        }

        @Override
        public boolean hasPermission(String permission) {
            return perms.contains(permission);
        }

        @Override
        public boolean bedrock() {
            return false;
        }

        @Override
        public Duration playtime() {
            return Duration.ofHours(1);
        }

        @Override
        public Audience audience() {
            return this;
        }

        @Override
        public <T> T onOwnThread(Supplier<T> work) {
            return work.get();
        }
    }

    private final List<Player> online = new ArrayList<>();
    private final List<RouteMessage> published = new ArrayList<>();
    private final List<String> staffNotices = new ArrayList<>();
    private final List<Instant> resentFrom = new ArrayList<>();
    private final Departures departures = new Departures(Clock.fixed(Instant.EPOCH, ZoneOffset.UTC));
    private final Instant now = Instant.parse("2026-10-29T12:00:00Z");

    private NetworkRoutes routes(boolean network) {
        Online players = new Online() {
            @Override
            public Optional<Chatter> byId(UUID id) {
                return online.stream()
                        .filter(p -> p.id().equals(id))
                        .map(p -> (Chatter) p)
                        .findFirst();
            }

            @Override
            public Optional<Chatter> byName(String name) {
                return online.stream()
                        .filter(p -> p.name().equals(name))
                        .map(p -> (Chatter) p)
                        .findFirst();
            }

            @Override
            public Collection<Chatter> all() {
                return List.copyOf(online);
            }
        };
        SettingsStore settings = new SettingsStore() {
            @Override
            public PlayerSettings settingsOf(UUID player) {
                return PlayerSettings.defaults();
            }

            @Override
            public void saveSettings(UUID player, PlayerSettings settings) {}
        };
        LocaleSource english = new LocaleSource() {
            @Override
            public Locale defaultLocale() {
                return Locale.ENGLISH;
            }

            @Override
            public Locale localeOf(Audience viewer) {
                return Locale.ENGLISH;
            }
        };
        Messages messages = new Messages(new MessageCatalog(Map.of(Locale.ENGLISH, Map.of()), Locale.ENGLISH), english);
        EventLines none = EventLines.silent();
        EventBook book = new EventBook(
                none,
                none,
                none,
                none,
                none,
                none,
                none,
                false,
                new EventLines("+ <display>", Map.of("vip", "+ VIP <display>"), Map.of()),
                new EventLines("<display> moved from <from> to <to>", Map.of(), Map.of()),
                new EventLines("- <display>", Map.of(), Map.of()),
                network,
                new EventBook.Resend(EventBook.ResendMode.MISSED, 10));
        return new NetworkRoutes(
                players,
                settings,
                messages,
                () -> book,
                () -> HERE,
                published::add,
                departures,
                (delay, task) -> task.run(),
                (permission, key, values) -> staffNotices.add(permission + " " + key.path()),
                STAFF,
                SEE_VANISHED,
                (player, from, until, max) -> resentFrom.add(from),
                ApiEvents.NONE,
                Clock.fixed(now, ZoneOffset.UTC));
    }

    @Test
    void theLandingServerPicksTheGroupLineShowsItAndSendsItOn() {
        Player alex = Player.of(ALEX, "Alex", List.of("vip"), false);
        Player sam = Player.of(SAM, "Sam", List.of(), false);
        online.addAll(List.of(alex, sam));

        routes(true).heard(new RouteMessage(RouteMessage.JOIN, ALEX, "Alex", "", HERE, "", ""));

        assertThat(published).singleElement().satisfies(said -> {
            assertThat(said.kind()).isEqualTo(RouteMessage.SAID);
            assertThat(said.line()).isEqualTo("+ VIP <display>");
        });
        assertThat(sam.read()).containsExactly("+ VIP Alex");
    }

    @Test
    void aMoveForAnotherServerIsLeftToThatServer() {
        online.add(Player.of(ALEX, "Alex", List.of(), false));

        routes(true).heard(new RouteMessage(RouteMessage.JOIN, ALEX, "Alex", "", "survival", "", ""));

        assertThat(published).isEmpty();
    }

    @Test
    void aVanishedStaffMemberComesInSilentlyAndOnlyThoseWhoSeeVanishedAreTold() {
        online.add(Player.of(ALEX, "Alex", List.of(), true, STAFF));

        routes(true).heard(new RouteMessage(RouteMessage.SWITCH, ALEX, "Alex", "survival", HERE, "", ""));

        assertThat(published).isEmpty();
        assertThat(staffNotices).containsExactly(SEE_VANISHED + " network.staff-moved");
    }

    @Test
    void aPlayerWhoMovedHereGetsTheLinesSaidSinceShortlyBeforeTheMove() {
        online.add(Player.of(ALEX, "Alex", List.of(), false));

        routes(true).heard(new RouteMessage(RouteMessage.SWITCH, ALEX, "Alex", "survival", HERE, "", ""));

        assertThat(resentFrom).containsExactly(now.minusSeconds(5));
    }

    @Test
    void theServerALeavingPlayerWasOnSaysTheQuitLineFromWhatItRemembers() {
        Player alex = Player.of(ALEX, "Alex", List.of(), false);
        departures.left(alex);

        routes(true).heard(new RouteMessage(RouteMessage.QUIT, ALEX, "Alex", HERE, "", "", ""));

        assertThat(published)
                .singleElement()
                .satisfies(said -> assertThat(said.line()).isEqualTo("- <display>"));
    }

    @Test
    void aLineAnotherServerPickedIsShownHereButNotAgainOnTheServerThatPickedIt() {
        Player sam = Player.of(SAM, "Sam", List.of(), false);
        online.add(sam);
        RouteMessage join = new RouteMessage(RouteMessage.JOIN, ALEX, "Alex", "", "survival", "", "");

        routes(true).heard(join.said("Alex", "+ <display>"));
        routes(true)
                .heard(new RouteMessage(RouteMessage.JOIN, ALEX, "Alex", "", HERE, "", "").said("Alex", "+ <display>"));

        assertThat(sam.read()).containsExactly("+ Alex");
    }

    @Test
    void withNetworkLinesOffNoJoinLineIsSaid() {
        online.add(Player.of(ALEX, "Alex", List.of(), false));

        routes(false).heard(new RouteMessage(RouteMessage.JOIN, ALEX, "Alex", "", HERE, "", ""));

        assertThat(published).isEmpty();
    }
}
