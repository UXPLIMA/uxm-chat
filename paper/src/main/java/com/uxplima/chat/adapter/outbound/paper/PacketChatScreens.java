package com.uxplima.chat.adapter.outbound.paper;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;

import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import net.kyori.adventure.text.Component;

import com.uxplima.chat.application.port.ChatScreens;
import com.uxplima.uxmlib.pipeline.PacketListener;
import com.uxplima.uxmlib.pipeline.PacketVerdict;
import com.uxplima.uxmlib.scheduler.Scheduler;
import io.netty.channel.Channel;
import org.jspecify.annotations.Nullable;

public final class PacketChatScreens implements ChatScreens, PacketListener, Connections.Hooks {

    private final ChatPackets packets;
    private final BooleanSupplier signed;
    private final Connections connections;
    private final Object blank;
    private final Map<UUID, Screen> screens = new ConcurrentHashMap<>();

    private record Screen(ChatWindow window, Channel channel) {}

    private PacketChatScreens(Plugin plugin, Scheduler scheduler, ChatPackets packets, BooleanSupplier signed) {
        this.packets = packets;
        this.signed = signed;
        this.blank = packets.systemMessage(Component.empty());
        this.connections = new Connections(plugin, scheduler, "chat-window", this, this);
    }

    public static ChatScreens install(Plugin plugin, Scheduler scheduler, BooleanSupplier signed) {
        Optional<ChatPackets> packets =
                ChatPackets.of(plugin.getServer().getClass().getClassLoader());
        if (packets.isEmpty()) {
            plugin.getSLF4JLogger()
                    .warn("This server's chat packets are not the ones uxmChat knows; a removed line clears the"
                            + " readers' chat and sends uxmChat's own lines again");
            return ChatScreens.none();
        }
        PacketChatScreens screens = new PacketChatScreens(plugin, scheduler, packets.get(), signed);
        screens.connections.start();
        return screens;
    }

    public void uninstall() {
        connections.stop();
        screens.clear();
    }

    @Override
    public boolean takeOut(UUID reader, List<Component> gone) {
        Screen screen = screens.get(reader);
        if (screen == null || signed.getAsBoolean() || !screen.channel().isActive()) {
            return false;
        }
        List<Component> lines = List.copyOf(gone);
        screen.channel().eventLoop().execute(() -> redraw(screen, lines));
        return true;
    }

    private void redraw(Screen screen, List<Component> gone) {
        Optional<ChatWindow.Redraw> redraw = screen.window().without(gone);
        if (redraw.isEmpty()) {
            return;
        }
        Channel channel = screen.channel();
        for (int line = 0; line < redraw.get().blanks(); line++) {
            var unused = channel.write(blank);
        }
        for (Object packet : redraw.get().replay()) {
            var unused = channel.write(packet);
        }
        channel.flush();
    }

    @Override
    public PacketVerdict onSend(@Nullable UUID player, Object packet) {
        if (player == null || packet == blank) {
            return PacketVerdict.pass();
        }
        Screen screen = screens.get(player);
        if (screen != null) {
            packets.message(packet).ifPresent(screen.window()::record);
        }
        return PacketVerdict.pass();
    }

    @Override
    public void opening(Player player, Channel channel) {
        screens.put(player.getUniqueId(), new Screen(new ChatWindow(), channel));
    }

    @Override
    public void closed(UUID player) {
        screens.remove(player);
    }
}
