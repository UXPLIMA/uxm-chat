package com.uxplima.chat.application.announce;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumSet;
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

import com.uxplima.chat.application.port.Chatter;
import com.uxplima.chat.application.port.Online;
import com.uxplima.chat.application.port.SettingsStore;
import com.uxplima.chat.domain.account.AccountKind;
import com.uxplima.chat.domain.announce.Announcement;
import com.uxplima.chat.domain.announce.Bundle;
import com.uxplima.chat.domain.announce.Surface;
import com.uxplima.chat.domain.settings.PlayerSettings;
import com.uxplima.uxmlib.text.message.LocaleSource;
import com.uxplima.uxmlib.text.message.MessageCatalog;
import com.uxplima.uxmlib.text.message.Messages;
import org.junit.jupiter.api.Test;

class AnnouncerTest {

    private record Player(UUID id, String name, String world, Set<String> perms, List<String> read)
            implements Chatter, Audience {

        static Player in(String world, String... perms) {
            return new Player(UUID.randomUUID(), "p" + world, world, Set.of(perms), new ArrayList<>());
        }

        @Override
        public void sendMessage(Component message) {
            read.add(PlainTextComponentSerializer.plainText().serialize(message).strip());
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
        public List<String> groups() {
            return List.of();
        }

        @Override
        public boolean vanished() {
            return false;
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
    private final List<Integer> dice = new ArrayList<>();

    private Announcer announcer(List<Bundle> bundles) {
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
                return Optional.empty();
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
        return new Announcer(
                () -> bundles,
                players,
                messages,
                settings,
                (chatter, text) -> text.replace("%world%", chatter.world()),
                () -> Announcer.Display.SHIPPED,
                (delay, task) -> {},
                Clock.fixed(Instant.EPOCH, ZoneOffset.UTC),
                bound -> dice.isEmpty() ? 0 : dice.removeFirst());
    }

    private static Announcement said(String id, boolean enabled, String condition, String... lines) {
        return new Announcement(
                id,
                List.of(lines),
                EnumSet.of(Surface.CHAT),
                "",
                "",
                List.of(),
                0,
                Duration.ZERO,
                false,
                false,
                enabled,
                condition);
    }

    private static Bundle bundle(boolean random, Announcement... announcements) {
        return new Bundle(
                "tips", Duration.ofMinutes(5), random, Optional.empty(), Optional.empty(), List.of(announcements));
    }

    @Test
    void anAnnouncementSwitchedOffIsSkipped() {
        Bundle tips = bundle(false, said("a", true, "", "A"), said("b", false, "", "B"), said("c", true, "", "C"));
        Announcer announcer = announcer(List.of(tips));

        assertThat(List.of(announcer.pick(tips), announcer.pick(tips), announcer.pick(tips)))
                .extracting(Announcement::id)
                .containsExactly("a", "c", "a");
    }

    @Test
    void aRandomBundleNeverSaysTheSameOneTwiceRunning() {
        Bundle tips = bundle(true, said("a", true, "", "A"), said("b", true, "", "B"));
        Announcer announcer = announcer(List.of(tips));
        dice.addAll(List.of(0, 0, 0));

        assertThat(List.of(announcer.pick(tips), announcer.pick(tips), announcer.pick(tips)))
                .extracting(Announcement::id)
                .containsExactly("a", "b", "a");
    }

    @Test
    void onlyThePlayersTheConditionLetsInHearIt() {
        Player hub = Player.in("hub");
        Player pvp = Player.in("pvp", "uxmchat.vip");
        online.addAll(List.of(hub, pvp));

        announcer(List.of()).say(said("vip", true, "permission:uxmchat.vip || world:hub", "Hello"));
        announcer(List.of()).say(said("broken", true, "world:", "Never"));

        assertThat(hub.read()).containsExactly("Hello");
        assertThat(pvp.read()).containsExactly("Hello");
    }

    @Test
    void aLineIsFilledInForEachReader() {
        Player hub = Player.in("hub");
        online.add(hub);

        announcer(List.of()).say(said("where", true, "", "You are in %world%"));

        assertThat(hub.read()).containsExactly("You are in hub");
    }

    @Test
    void aPreviewShowsOneTheConditionWouldKeepAway() {
        Player hub = Player.in("hub");

        announcer(List.of()).preview(hub, said("vip", true, "permission:uxmchat.vip", "For VIPs"));

        assertThat(hub.read()).containsExactly("For VIPs");
    }
}
