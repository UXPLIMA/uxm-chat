package com.uxplima.chat.api;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import org.bukkit.Bukkit;

public interface UxmChat {

    static Optional<UxmChat> get() {
        return Optional.ofNullable(Bukkit.getServicesManager().load(UxmChat.class));
    }

    Set<String> activeFeatures();

    List<ChannelInfo> channels();

    Optional<String> channelOf(UUID player);

    Optional<String> tagOf(UUID player);

    Optional<String> colourOf(UUID player);

    boolean isMuted(UUID player);

    Optional<String> serverOf(UUID player);

    List<NetworkPlayer> networkPlayers();

    SayResult say(String channel, String author, String authorId, String text, String source);

    static boolean isOutside(UUID sender) {
        return sender.getMostSignificantBits() == 0L;
    }

    record ChannelInfo(String name, boolean network) {}

    record NetworkPlayer(UUID id, String name, String server) {}

    enum SayResult {
        SENT,
        NO_CHANNEL,
        BLOCKED
    }
}
