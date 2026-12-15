package com.uxplima.chat.domain.line;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

import com.uxplima.chat.domain.channel.ChannelId;

public record ChatLine(
        LineId id,
        UUID sender,
        String senderName,
        ChannelId channel,
        String text,
        String server,
        String world,
        double x,
        double y,
        double z,
        Instant sentAt) {

    public ChatLine {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(sender, "sender");
        Objects.requireNonNull(senderName, "senderName");
        Objects.requireNonNull(channel, "channel");
        Objects.requireNonNull(text, "text");
        Objects.requireNonNull(server, "server");
        Objects.requireNonNull(world, "world");
        Objects.requireNonNull(sentAt, "sentAt");
    }

    public boolean near(String readerWorld, double rx, double ry, double rz, int radius) {
        if (!world.equals(readerWorld)) {
            return false;
        }
        double dx = rx - x;
        double dy = ry - y;
        double dz = rz - z;
        return dx * dx + dy * dy + dz * dz <= (double) radius * radius;
    }
}
