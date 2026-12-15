package com.uxplima.chat.application.chat;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.title.Title;

import com.uxplima.chat.application.message.ChatKeys;
import com.uxplima.chat.application.port.Chatter;
import com.uxplima.chat.application.port.IgnoreStore;
import com.uxplima.chat.application.port.SettingsStore;
import com.uxplima.chat.application.port.Timers;
import com.uxplima.chat.domain.settings.PlayerSettings;
import com.uxplima.chat.domain.settings.Toggle;
import com.uxplima.chat.domain.social.IgnoreMode;
import com.uxplima.uxmlib.text.Text;
import com.uxplima.uxmlib.text.message.Messages;

public final class MentionAlerts {

    private final SettingsStore settings;
    private final IgnoreStore ignores;
    private final Messages messages;
    private final Timers timers;
    private final Clock clock;
    private final Duration cooldown;
    private final String sound;
    private final Map<String, Instant> lastAlert = new ConcurrentHashMap<>();

    public MentionAlerts(
            SettingsStore settings,
            IgnoreStore ignores,
            Messages messages,
            Timers timers,
            Clock clock,
            Duration cooldown,
            String sound) {
        this.settings = Objects.requireNonNull(settings, "settings");
        this.ignores = Objects.requireNonNull(ignores, "ignores");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.timers = Objects.requireNonNull(timers, "timers");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.cooldown = Objects.requireNonNull(cooldown, "cooldown");
        this.sound = Objects.requireNonNull(sound, "sound");
    }

    public void alert(Chatter reader, UUID speaker, String speakerName, String channel) {
        if (reader.id().equals(speaker)) {
            return;
        }
        PlayerSettings chosen = settings.settingsOf(reader.id());
        if (!chosen.isOn(Toggle.MENTIONS) || ignores.of(reader.id()).hides(speaker, IgnoreMode.MENTION)) {
            return;
        }
        Instant now = clock.instant();
        String pair = speaker + "/" + reader.id();
        Instant last = lastAlert.get(pair);
        if (last != null && last.plus(cooldown).isAfter(now)) {
            return;
        }
        lastAlert.put(pair, now);
        var player = Text.placeholder("player", speakerName);
        switch (chosen.mentionStyle()) {
            case SOUND -> playSound(reader);
            case ACTION_BAR -> {
                reader.audience().sendActionBar(messages.render(reader.audience(), ChatKeys.MENTION_ACTIONBAR, player));
                playSound(reader);
            }
            case TITLE -> {
                reader.audience()
                        .showTitle(Title.title(
                                messages.render(reader.audience(), ChatKeys.MENTION_TITLE, player),
                                messages.render(reader.audience(), ChatKeys.MENTION_SUBTITLE, player)));
                playSound(reader);
            }
            case BOSS_BAR -> {
                BossBar bar = BossBar.bossBar(
                        messages.render(
                                reader.audience(),
                                ChatKeys.MENTION_BOSSBAR,
                                player,
                                Text.placeholder("channel", channel)),
                        1f,
                        BossBar.Color.YELLOW,
                        BossBar.Overlay.PROGRESS);
                reader.audience().showBossBar(bar);
                timers.later(Duration.ofSeconds(4), () -> reader.audience().hideBossBar(bar));
                playSound(reader);
            }
            case NONE -> {}
        }
    }

    private void playSound(Chatter reader) {
        if (sound.isEmpty() || !settings.settingsOf(reader.id()).isOn(Toggle.SOUNDS)) {
            return;
        }
        reader.audience().playSound(Sound.sound(Key.key(sound), Sound.Source.MASTER, 0.6f, 1.2f));
    }

    public void forget(UUID player) {
        lastAlert.keySet().removeIf(pair -> pair.contains(player.toString()));
    }
}
