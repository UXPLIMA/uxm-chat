package com.uxplima.chat.adapter.outbound.paper;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;

import org.bukkit.Server;
import org.bukkit.entity.Player;

import net.kyori.adventure.text.Component;

import com.uxplima.chat.application.cosmetic.Tags;
import com.uxplima.chat.application.port.Chatter;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.text.Text;
import com.uxplima.uxmlib.text.message.Messages;

public final class TagSurfaces {

    private final Server server;
    private final Scheduler scheduler;
    private final Players players;
    private final Tags tags;
    private final BooleanSupplier tabList;
    private final BooleanSupplier displayName;
    private final Messages messages;
    private final Map<UUID, Component> shown = new ConcurrentHashMap<>();

    @SuppressWarnings("TooManyParameters")
    public TagSurfaces(
            Server server,
            Scheduler scheduler,
            Players players,
            Tags tags,
            BooleanSupplier tabList,
            BooleanSupplier displayName,
            Messages messages) {
        this.server = Objects.requireNonNull(server, "server");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.players = Objects.requireNonNull(players, "players");
        this.tags = Objects.requireNonNull(tags, "tags");
        this.tabList = Objects.requireNonNull(tabList, "tabList");
        this.displayName = Objects.requireNonNull(displayName, "displayName");
        this.messages = Objects.requireNonNull(messages, "messages");
    }

    public void forget(UUID player) {
        shown.remove(player);
    }

    public void refreshAll(long millis) {
        if (!tabList.getAsBoolean() && !displayName.getAsBoolean()) {
            return;
        }
        List<? extends Player> online = List.copyOf(server.getOnlinePlayers());
        for (Player player : online) {
            Chatter chatter = players.of(player);
            Component name = tags.shown(chatter, millis)
                    .map(source ->
                            Text.mini(tags.catalog().wrapper().replace("<tag>", messages.expandLine(player, source))))
                    .orElse(Component.empty())
                    .append(Text.mini(chatter.displayName()));
            if (name.equals(shown.put(player.getUniqueId(), name))) {
                continue;
            }
            scheduler.entity(player, () -> {
                if (tabList.getAsBoolean()) {
                    player.playerListName(name);
                }
                if (displayName.getAsBoolean()) {
                    player.displayName(name);
                }
            });
        }
    }
}
