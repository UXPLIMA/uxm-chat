package com.uxplima.chat.adapter.outbound.paper;

import java.time.Duration;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Supplier;

import org.bukkit.Location;
import org.bukkit.Statistic;
import org.bukkit.entity.Player;
import org.bukkit.metadata.MetadataValue;

import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;

import com.uxplima.chat.application.port.Chatter;
import com.uxplima.chat.application.text.Escapes;
import com.uxplima.chat.domain.account.AccountKind;
import com.uxplima.uxmlib.scheduler.RegionCall;
import com.uxplima.uxmlib.scheduler.Scheduler;

public final class PaperChatter implements Chatter {

    private final Player player;
    private final Scheduler scheduler;
    private final Players players;

    PaperChatter(Player player, Scheduler scheduler, Players players) {
        this.player = Objects.requireNonNull(player, "player");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.players = Objects.requireNonNull(players, "players");
    }

    public Player player() {
        return player;
    }

    @Override
    public UUID id() {
        return player.getUniqueId();
    }

    @Override
    public String name() {
        return player.getName();
    }

    @Override
    public String displayName() {
        return players.nickOf(id()).orElseGet(() -> Escapes.escape(player.getName()));
    }

    @Override
    public AccountKind kind() {
        if (players.bedrock(id())) {
            return AccountKind.FLOODGATE;
        }
        return players.onlineMode() ? AccountKind.PREMIUM : AccountKind.OFFLINE;
    }

    @Override
    public String world() {
        return player.getWorld().getName();
    }

    @Override
    public String gameMode() {
        return player.getGameMode().name().toLowerCase(Locale.ROOT);
    }

    @Override
    public double x() {
        return location().getX();
    }

    @Override
    public double y() {
        return location().getY();
    }

    @Override
    public double z() {
        return location().getZ();
    }

    @Override
    public boolean hasPermission(String permission) {
        return player.hasPermission(permission);
    }

    @Override
    public List<String> groups() {
        return players.groupsOf(this);
    }

    @Override
    @SuppressWarnings("deprecation")
    public boolean vanished() {
        for (MetadataValue value : player.getMetadata("vanished")) {
            if (value.asBoolean()) {
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean bedrock() {
        return players.bedrock(id());
    }

    @Override
    public Duration playtime() {
        return Duration.ofSeconds(player.getStatistic(Statistic.PLAY_ONE_MINUTE) / 20L);
    }

    @Override
    public Audience audience() {
        return player;
    }

    @Override
    public void keep(Component line) {
        players.kept(player.getUniqueId(), line);
    }

    @Override
    @SuppressWarnings("NullAway")
    public <T> T onOwnThread(Supplier<T> work) {
        return RegionCall.on(scheduler, player, work).orElse(null);
    }

    private Location location() {
        return Objects.requireNonNull(player.getLocation(), "an online player stands somewhere");
    }
}
