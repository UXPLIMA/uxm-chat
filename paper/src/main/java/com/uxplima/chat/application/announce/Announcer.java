package com.uxplima.chat.application.announce;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalTime;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.IntUnaryOperator;
import java.util.function.Supplier;

import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.key.InvalidKeyException;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.title.Title;

import com.uxplima.chat.application.port.Chatter;
import com.uxplima.chat.application.port.Online;
import com.uxplima.chat.application.port.ServerPlaceholders;
import com.uxplima.chat.application.port.SettingsStore;
import com.uxplima.chat.application.port.Timers;
import com.uxplima.chat.domain.announce.Announcement;
import com.uxplima.chat.domain.announce.Bundle;
import com.uxplima.chat.domain.announce.Gate;
import com.uxplima.chat.domain.announce.Surface;
import com.uxplima.chat.domain.settings.Toggle;
import com.uxplima.uxmlib.text.CenteredTextPadder;
import com.uxplima.uxmlib.text.message.Messages;
import org.jspecify.annotations.Nullable;

public final class Announcer {

    public record Display(
            Duration fadeIn,
            Duration stay,
            Duration fadeOut,
            BossBar.Color barColour,
            BossBar.Overlay barOverlay,
            Duration barTime) {

        public static final Display SHIPPED = new Display(
                Duration.ofMillis(500),
                Duration.ofMillis(3000),
                Duration.ofMillis(500),
                BossBar.Color.BLUE,
                BossBar.Overlay.PROGRESS,
                Duration.ofSeconds(8));

        public Display {
            Objects.requireNonNull(fadeIn, "fadeIn");
            Objects.requireNonNull(stay, "stay");
            Objects.requireNonNull(fadeOut, "fadeOut");
            Objects.requireNonNull(barColour, "barColour");
            Objects.requireNonNull(barOverlay, "barOverlay");
            Objects.requireNonNull(barTime, "barTime");
        }
    }

    private final Supplier<List<Bundle>> bundles;
    private final Online online;
    private final Messages messages;
    private final SettingsStore settings;
    private final ServerPlaceholders placeholders;
    private final Supplier<Display> display;
    private final Timers timers;
    private final Clock clock;
    private final IntUnaryOperator random;
    private final Map<String, Instant> lastRun = new ConcurrentHashMap<>();
    private final Map<String, Integer> next = new ConcurrentHashMap<>();
    private final Map<String, String> lastSaid = new ConcurrentHashMap<>();
    private final Map<UUID, Set<String>> heard = new ConcurrentHashMap<>();

    @SuppressWarnings("TooManyParameters")
    public Announcer(
            Supplier<List<Bundle>> bundles,
            Online online,
            Messages messages,
            SettingsStore settings,
            ServerPlaceholders placeholders,
            Supplier<Display> display,
            Timers timers,
            Clock clock) {
        this(
                bundles,
                online,
                messages,
                settings,
                placeholders,
                display,
                timers,
                clock,
                bound -> ThreadLocalRandom.current().nextInt(bound));
    }

    @SuppressWarnings("TooManyParameters")
    public Announcer(
            Supplier<List<Bundle>> bundles,
            Online online,
            Messages messages,
            SettingsStore settings,
            ServerPlaceholders placeholders,
            Supplier<Display> display,
            Timers timers,
            Clock clock,
            IntUnaryOperator random) {
        this.bundles = Objects.requireNonNull(bundles, "bundles");
        this.online = Objects.requireNonNull(online, "online");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.settings = Objects.requireNonNull(settings, "settings");
        this.placeholders = Objects.requireNonNull(placeholders, "placeholders");
        this.display = Objects.requireNonNull(display, "display");
        this.timers = Objects.requireNonNull(timers, "timers");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.random = Objects.requireNonNull(random, "random");
    }

    public void tick() {
        Instant now = clock.instant();
        LocalTime time = LocalTime.now(clock);
        for (Bundle bundle : bundles.get()) {
            if (bundle.announcements().stream().noneMatch(Announcement::enabled) || !bundle.open(time)) {
                continue;
            }
            Instant last = lastRun.get(bundle.id());
            if (last == null) {
                lastRun.put(bundle.id(), now);
                continue;
            }
            if (last.plus(bundle.interval()).isAfter(now)) {
                continue;
            }
            lastRun.put(bundle.id(), now);
            Announcement picked = pick(bundle);
            if (picked != null) {
                say(picked);
            }
        }
    }

    public void say(Announcement announcement) {
        Collection<Chatter> players = online.all();
        if (players.size() < announcement.minOnline()) {
            return;
        }
        Gate gate = announcement.gate();
        for (Chatter player : players) {
            if (hears(player, announcement, gate)) {
                show(player, announcement);
            }
        }
    }

    public void preview(Chatter player, Announcement announcement) {
        show(Objects.requireNonNull(player, "player"), Objects.requireNonNull(announcement, "announcement"));
    }

    public void forget(UUID player) {
        heard.remove(player);
    }

    @Nullable Announcement pick(Bundle bundle) {
        List<Announcement> on =
                bundle.announcements().stream().filter(Announcement::enabled).toList();
        if (on.isEmpty()) {
            return null;
        }
        Announcement picked;
        if (bundle.random()) {
            int index = random.applyAsInt(on.size());
            String last = lastSaid.get(bundle.id());
            if (on.size() > 1 && on.get(index).id().equals(last)) {
                index = (index + 1) % on.size();
            }
            picked = on.get(index);
        } else {
            int index = next.merge(bundle.id(), 1, Integer::sum) - 1;
            picked = on.get(Math.floorMod(index, on.size()));
        }
        lastSaid.put(bundle.id(), picked.id());
        return picked;
    }

    private boolean hears(Chatter player, Announcement announcement, Gate gate) {
        if (!settings.settingsOf(player.id()).isOn(Toggle.ANNOUNCEMENTS)) {
            return false;
        }
        if (!announcement.permission().isBlank() && !player.hasPermission(announcement.permission())) {
            return false;
        }
        if (!announcement.worlds().isEmpty() && !announcement.worlds().contains(player.world())) {
            return false;
        }
        if (player.playtime().compareTo(announcement.minPlaytime()) < 0) {
            return false;
        }
        if (!gate.test(viewer(player))) {
            return false;
        }
        if (announcement.oncePerSession()) {
            return heard.computeIfAbsent(player.id(), id -> ConcurrentHashMap.newKeySet())
                    .add(announcement.id());
        }
        return true;
    }

    private Gate.Viewer viewer(Chatter player) {
        return new Gate.Viewer() {
            @Override
            public boolean hasPermission(String node) {
                return player.hasPermission(node);
            }

            @Override
            public String world() {
                return player.world();
            }

            @Override
            public String gameMode() {
                return player.gameMode();
            }

            @Override
            public String placeholders(String text) {
                return placeholders.apply(player, text);
            }
        };
    }

    private Component draw(Chatter player, String line) {
        var audience = player.audience();
        String expanded = messages.expandLine(audience, line);
        if (expanded.indexOf('%') < 0) {
            return messages.renderLine(audience, line);
        }
        return messages.renderLine(audience, placeholders.apply(player, expanded));
    }

    private void show(Chatter player, Announcement announcement) {
        var audience = player.audience();
        List<Component> drawn =
                announcement.lines().stream().map(line -> draw(player, line)).toList();
        Display shown = display.get();
        Set<Surface> surfaces = announcement.surfaces();
        if (surfaces.contains(Surface.CHAT)) {
            drawn.forEach(
                    line -> audience.sendMessage(announcement.centred() ? CenteredTextPadder.centred(line) : line));
        }
        if (surfaces.contains(Surface.ACTION_BAR)) {
            audience.sendActionBar(drawn.getFirst());
        }
        if (surfaces.contains(Surface.TITLE)) {
            audience.showTitle(Title.title(
                    drawn.getFirst(),
                    drawn.size() > 1 ? drawn.get(1) : Component.empty(),
                    Title.Times.times(shown.fadeIn(), shown.stay(), shown.fadeOut())));
        }
        if (surfaces.contains(Surface.BOSS_BAR)) {
            BossBar bar = BossBar.bossBar(drawn.getFirst(), 1.0f, shown.barColour(), shown.barOverlay());
            audience.showBossBar(bar);
            timers.later(shown.barTime(), () -> audience.hideBossBar(bar));
        }
        if (surfaces.contains(Surface.SOUND) && !announcement.sound().isBlank()) {
            try {
                audience.playSound(Sound.sound(Key.key(announcement.sound()), Sound.Source.MASTER, 1f, 1f));
            } catch (InvalidKeyException unknown) {
                // ignored
            }
        }
    }
}
