package com.uxplima.chat.adapter.inbound.listener;

import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import com.uxplima.chat.adapter.outbound.paper.Players;
import com.uxplima.chat.application.port.Chatter;
import com.uxplima.uxmlib.scheduler.Scheduler;

public final class SessionListener implements Listener {

    private final Players players;
    private final Consumer<UUID> load;
    private final Consumer<UUID> unload;
    private final Scheduler scheduler;
    private final Set<UUID> read = ConcurrentHashMap.newKeySet();
    private final List<Consumer<Chatter>> joins = new CopyOnWriteArrayList<>();
    private final List<Consumer<Chatter>> quits = new CopyOnWriteArrayList<>();

    public SessionListener(Players players, Consumer<UUID> load, Consumer<UUID> unload, Scheduler scheduler) {
        this.players = Objects.requireNonNull(players, "players");
        this.load = Objects.requireNonNull(load, "load");
        this.unload = Objects.requireNonNull(unload, "unload");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
    }

    public void catchUp(Collection<? extends Player> online) {
        online.forEach(this::readThenJoin);
    }

    public void onJoin(Consumer<Chatter> hook) {
        joins.add(Objects.requireNonNull(hook, "hook"));
    }

    public void onQuit(Consumer<Chatter> hook) {
        quits.add(Objects.requireNonNull(hook, "hook"));
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void preLogin(AsyncPlayerPreLoginEvent event) {
        if (event.getLoginResult() == AsyncPlayerPreLoginEvent.Result.ALLOWED) {
            load.accept(event.getUniqueId());
            read.add(event.getUniqueId());
        }
    }

    @EventHandler(priority = EventPriority.NORMAL)
    public void join(PlayerJoinEvent event) {
        if (read.contains(event.getPlayer().getUniqueId())) {
            started(event.getPlayer());
        } else {
            readThenJoin(event.getPlayer());
        }
    }

    private void readThenJoin(Player player) {
        UUID id = player.getUniqueId();
        scheduler.async(() -> {
            load.accept(id);
            read.add(id);
            scheduler.entity(player, () -> {
                if (player.isOnline()) {
                    started(player);
                }
            });
        });
    }

    private void started(Player player) {
        Chatter chatter = players.of(player);
        for (Consumer<Chatter> hook : joins) {
            try {
                hook.accept(chatter);
            } catch (RuntimeException broken) {
                player.getServer().getLogger().warning("A join step of uxmChat failed: " + broken);
            }
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void quit(PlayerQuitEvent event) {
        Chatter chatter = players.of(event.getPlayer());
        for (Consumer<Chatter> hook : quits) {
            try {
                hook.accept(chatter);
            } catch (RuntimeException broken) {
                event.getPlayer().getServer().getLogger().warning("A quit step of uxmChat failed: " + broken);
            }
        }
        unload.accept(event.getPlayer().getUniqueId());
        read.remove(event.getPlayer().getUniqueId());
    }
}
