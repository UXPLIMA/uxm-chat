package com.uxplima.chat.adapter.outbound.paper;

import java.time.Duration;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.Plugin;

import com.uxplima.uxmlib.pipeline.ChannelResolver;
import com.uxplima.uxmlib.pipeline.PacketListener;
import com.uxplima.uxmlib.pipeline.PacketListenerRegistry;
import com.uxplima.uxmlib.pipeline.PacketPipeline;
import com.uxplima.uxmlib.scheduler.Scheduler;
import io.netty.channel.Channel;

final class Connections implements Listener {

    private static final Duration REORDER_DELAY = Duration.ofSeconds(2);

    interface Hooks {

        void opening(Player player, Channel channel);

        void closed(UUID player);
    }

    private final Plugin plugin;
    private final Scheduler scheduler;
    private final Hooks hooks;
    private final ChannelResolver channels = new ChannelResolver();
    private final PacketPipeline pipeline;

    Connections(Plugin plugin, Scheduler scheduler, String name, PacketListener listener, Hooks hooks) {
        this.plugin = plugin;
        this.scheduler = scheduler;
        this.hooks = hooks;
        PacketListenerRegistry registry = new PacketListenerRegistry();
        registry.register(listener);
        this.pipeline = new PacketPipeline(
                channels,
                registry,
                "uxmchat-" + name + "-" + plugin.getName().toLowerCase(Locale.ROOT),
                fault -> plugin.getSLF4JLogger().warn("The {} packet handler failed", name, fault));
    }

    void start() {
        plugin.getServer().getPluginManager().registerEvents(this, plugin);
        for (Player online : plugin.getServer().getOnlinePlayers()) {
            open(online);
        }
    }

    void stop() {
        HandlerList.unregisterAll(this);
        for (Player online : plugin.getServer().getOnlinePlayers()) {
            hooks.closed(online.getUniqueId());
            pipeline.eject(online);
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        open(player);
        scheduler.entityLater(player, REORDER_DELAY, () -> pipeline.reorder(player));
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        hooks.closed(event.getPlayer().getUniqueId());
        pipeline.eject(event.getPlayer());
    }

    private void open(Player player) {
        Optional<Channel> channel = channels.resolve(player);
        if (channel.isEmpty()) {
            return;
        }
        hooks.opening(player, channel.get());
        if (!pipeline.inject(player)) {
            hooks.closed(player.getUniqueId());
        }
    }
}
