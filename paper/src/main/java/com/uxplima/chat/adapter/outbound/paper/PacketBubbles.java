package com.uxplima.chat.adapter.outbound.paper;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import java.util.stream.IntStream;

import org.bukkit.Location;
import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import net.kyori.adventure.text.Component;

import com.uxplima.chat.adapter.outbound.PluginSettings;
import com.uxplima.chat.application.chat.LineObserver;
import com.uxplima.chat.application.chat.Prepared;
import com.uxplima.chat.application.port.Chatter;
import com.uxplima.chat.application.port.SettingsStore;
import com.uxplima.chat.domain.channel.ChannelKind;
import com.uxplima.chat.domain.settings.Toggle;
import com.uxplima.uxmlib.nametag.Alignment;
import com.uxplima.uxmlib.nametag.Appearance;
import com.uxplima.uxmlib.nametag.Billboard;
import com.uxplima.uxmlib.nametag.NametagPackets;
import com.uxplima.uxmlib.nametag.internal.NmsNametagPackets;
import com.uxplima.uxmlib.pipeline.ChannelResolver;
import com.uxplima.uxmlib.pipeline.PacketListener;
import com.uxplima.uxmlib.pipeline.PacketSender;
import com.uxplima.uxmlib.pipeline.PacketVerdict;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.text.Text;
import com.uxplima.uxmlib.text.message.Messages;
import io.netty.channel.Channel;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

public final class PacketBubbles implements LineObserver, PacketListener, Connections.Hooks {

    private final Scheduler scheduler;
    private final SettingsStore settings;
    private final Messages messages;
    private final Supplier<PluginSettings.Bubbles> config;
    private final PassengerPackets passengers;
    private final NametagPackets packets;
    private final Connections connections;
    private final Server server;
    private final Map<UUID, Viewer> viewers = new ConcurrentHashMap<>();
    private final Map<UUID, Shown> shown = new ConcurrentHashMap<>();

    private record Viewer(Channel channel, Riders riders) {}

    private record Shown(int id, int vehicle, List<UUID> viewers) {}

    private PacketBubbles(
            Plugin plugin,
            Scheduler scheduler,
            SettingsStore settings,
            Messages messages,
            Supplier<PluginSettings.Bubbles> config,
            PassengerPackets passengers,
            NametagPackets packets) {
        this.server = plugin.getServer();
        this.scheduler = scheduler;
        this.settings = settings;
        this.messages = messages;
        this.config = config;
        this.passengers = passengers;
        this.packets = packets;
        this.connections = new Connections(plugin, scheduler, "bubbles", this, this);
    }

    public static Optional<PacketBubbles> install(
            Plugin plugin,
            Scheduler scheduler,
            SettingsStore settings,
            Messages messages,
            Supplier<PluginSettings.Bubbles> config) {
        Optional<PassengerPackets> passengers =
                PassengerPackets.of(plugin.getServer().getClass().getClassLoader());
        NametagPackets packets;
        try {
            packets = new NmsNametagPackets(new PacketSender(new ChannelResolver()));
        } catch (RuntimeException | LinkageError unknown) {
            packets = null;
        }
        if (passengers.isEmpty() || packets == null) {
            plugin.getSLF4JLogger()
                    .warn("This server's entity packets are not the ones uxmChat knows; chat bubbles are off");
            return Optional.empty();
        }
        PacketBubbles bubbles = new PacketBubbles(
                plugin,
                scheduler,
                Objects.requireNonNull(settings, "settings"),
                Objects.requireNonNull(messages, "messages"),
                Objects.requireNonNull(config, "config"),
                passengers.get(),
                packets);
        bubbles.connections.start();
        return Optional.of(bubbles);
    }

    public void uninstall() {
        List.copyOf(shown.keySet()).forEach(this::takeDown);
        connections.stop();
    }

    @Override
    public void delivered(Prepared line, List<Chatter> readers, boolean local) {
        if (!local
                || !line.channel().readPermission().isEmpty()
                || line.channel().kind() == ChannelKind.WORLD) {
            return;
        }
        Player speaker = server.getPlayer(line.line().sender());
        if (speaker == null || !settings.settingsOf(speaker.getUniqueId()).isOn(Toggle.BUBBLES)) {
            return;
        }
        PluginSettings.Bubbles current = config.get();
        String plain = line.body().plain();
        String words = plain.length() > current.maxLength() ? plain.substring(0, current.maxLength()) + "..." : plain;
        String format = readers.stream()
                .filter(reader -> reader.id().equals(speaker.getUniqueId()))
                .findFirst()
                .flatMap(chatter -> chatter.groups().stream()
                        .map(group -> current.groups().get(group))
                        .filter(Objects::nonNull)
                        .findFirst())
                .orElse(current.format());
        List<Player> nearby = readers.stream()
                .filter(reader -> !reader.id().equals(speaker.getUniqueId()))
                .filter(reader -> settings.settingsOf(reader.id()).isOn(Toggle.BUBBLES))
                .map(reader -> server.getPlayer(reader.id()))
                .filter(Objects::nonNull)
                .toList();
        scheduler.entity(speaker, () -> show(speaker, format, words, nearby, current));
    }

    private void show(
            Player speaker, String format, String words, List<Player> nearby, PluginSettings.Bubbles current) {
        Location at = Objects.requireNonNull(speaker.getLocation(), "location");
        double reach = current.distance() * current.distance();
        int id = packets.allocateEntityId();
        int vehicle = speaker.getEntityId();
        Appearance appearance = appearance(current);
        double y = at.getY() + speaker.getHeight();
        List<UUID> told = new ArrayList<>();
        for (Player reader : nearby) {
            Viewer viewer = viewers.get(reader.getUniqueId());
            if (viewer == null
                    || !speaker.isTrackedBy(reader)
                    || !reader.getWorld().equals(speaker.getWorld())
                    || Objects.requireNonNull(reader.getLocation()).distanceSquared(at) > reach) {
                continue;
            }
            Component text = Text.mini(messages.expandLine(reader, format), Text.placeholder("message", words));
            Object spawn = packets.spawnPacket(id, at.getX(), y, at.getZ());
            Object paint =
                    packets.metadataPacket(id, text, appearance, Appearance.FULL_OPACITY, appearance.translation());
            viewer.channel().eventLoop().execute(() -> {
                Object seat = packets.mountPacket(vehicle, viewer.riders().add(vehicle, id));
                var unused = viewer.channel().writeAndFlush(packets.bundle(List.of(spawn, paint, seat)));
            });
            told.add(reader.getUniqueId());
        }
        if (told.isEmpty()) {
            return;
        }
        Shown bubble = new Shown(id, vehicle, List.copyOf(told));
        UUID speakerId = speaker.getUniqueId();
        Shown before = shown.put(speakerId, bubble);
        if (before != null) {
            hide(before);
        }
        scheduler.asyncLater(current.time(), () -> {
            if (shown.remove(speakerId, bubble)) {
                hide(bubble);
            }
        });
    }

    private static Appearance appearance(PluginSettings.Bubbles current) {
        Appearance plain = Appearance.defaults();
        return new Appearance(
                Billboard.CENTER,
                current.background(),
                current.shadow(),
                false,
                Alignment.CENTER,
                plain.lineWidth(),
                plain.viewRange(),
                new Vector3f(0f, (float) current.height(), 0f),
                plain.scale(),
                0,
                false,
                plain.obscuredOpacity());
    }

    private void takeDown(UUID speaker) {
        Shown bubble = shown.remove(speaker);
        if (bubble != null) {
            hide(bubble);
        }
    }

    private void hide(Shown bubble) {
        for (UUID reader : bubble.viewers()) {
            Viewer viewer = viewers.get(reader);
            if (viewer == null) {
                continue;
            }
            viewer.channel().eventLoop().execute(() -> {
                viewer.riders().remove(bubble.vehicle(), bubble.id());
                var unused = viewer.channel().writeAndFlush(packets.removePacket(new int[] {bubble.id()}));
            });
        }
    }

    @Override
    public PacketVerdict onSend(@Nullable UUID player, Object packet) {
        Viewer viewer = player == null ? null : viewers.get(player);
        if (viewer == null) {
            return PacketVerdict.pass();
        }
        Optional<PassengerPackets.Seated> seated = passengers.seated(packet);
        if (seated.isPresent()) {
            int vehicle = seated.get().vehicle();
            return viewer.riders()
                    .seated(vehicle, seated.get().passengers())
                    .map(all -> PacketVerdict.rewrite(packets.mountPacket(vehicle, all)))
                    .orElse(PacketVerdict.pass());
        }
        Optional<int[]> removed = passengers.removed(packet);
        if (removed.isPresent()) {
            int[] riding = viewer.riders().removed(removed.get());
            if (riding.length > 0) {
                return PacketVerdict.rewrite(
                        packets.removePacket(IntStream.concat(IntStream.of(removed.get()), IntStream.of(riding))
                                .toArray()));
            }
        }
        return PacketVerdict.pass();
    }

    @Override
    public void opening(Player player, Channel channel) {
        viewers.put(player.getUniqueId(), new Viewer(channel, new Riders()));
    }

    @Override
    public void closed(UUID player) {
        takeDown(player);
        viewers.remove(player);
    }
}
