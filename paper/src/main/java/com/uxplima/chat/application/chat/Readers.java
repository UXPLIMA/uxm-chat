package com.uxplima.chat.application.chat;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

import com.uxplima.chat.application.Permissions;
import com.uxplima.chat.application.port.Chatter;
import com.uxplima.chat.application.port.IgnoreStore;
import com.uxplima.chat.application.port.MembershipStore;
import com.uxplima.chat.application.port.Online;
import com.uxplima.chat.application.port.SettingsStore;
import com.uxplima.chat.domain.channel.Channel;
import com.uxplima.chat.domain.channel.ChannelCatalog;
import com.uxplima.chat.domain.channel.ChannelKind;
import com.uxplima.chat.domain.channel.Membership;
import com.uxplima.chat.domain.channel.WorldGroups;
import com.uxplima.chat.domain.settings.Toggle;
import com.uxplima.chat.domain.social.IgnoreMode;

public final class Readers {

    public static final String STAFF_LISTEN = Permissions.STAFF_LISTEN;

    private final Online online;
    private final MembershipStore memberships;
    private final SettingsStore settings;
    private final IgnoreStore ignores;

    public Readers(Online online, MembershipStore memberships, SettingsStore settings, IgnoreStore ignores) {
        this.online = Objects.requireNonNull(online, "online");
        this.memberships = Objects.requireNonNull(memberships, "memberships");
        this.settings = Objects.requireNonNull(settings, "settings");
        this.ignores = Objects.requireNonNull(ignores, "ignores");
    }

    public record Place(String world, double x, double y, double z) {}

    public List<Chatter> of(
            Channel channel,
            ChannelCatalog catalog,
            UUID sender,
            @org.jspecify.annotations.Nullable Place place,
            WorldGroups groups) {
        List<Chatter> readers = new ArrayList<>();
        for (Chatter reader : online.all()) {
            if (reader.id().equals(sender)) {
                readers.add(reader);
                continue;
            }
            if (!hears(reader, channel, catalog)) {
                continue;
            }
            if (!channel.readPermission().isEmpty() && !reader.hasPermission(channel.readPermission())) {
                continue;
            }
            if (!settings.settingsOf(reader.id()).isOn(Toggle.PUBLIC_CHAT)) {
                continue;
            }
            if (ignores.of(reader.id()).hides(sender, IgnoreMode.CHAT)) {
                continue;
            }
            if (place != null && !near(reader, channel, place, groups)) {
                continue;
            }
            readers.add(reader);
        }
        return readers;
    }

    public boolean hears(Chatter reader, Channel channel, ChannelCatalog catalog) {
        if (channel.staffListen() && reader.hasPermission(STAFF_LISTEN)) {
            return true;
        }
        Membership membership = memberships
                .membershipOf(reader.id())
                .orElseGet(() -> new Membership(catalog.fallbackId(), java.util.Set.of()));
        return membership.hears(channel.id());
    }

    private static boolean near(Chatter reader, Channel channel, Place place, WorldGroups groups) {
        if (channel.kind() == ChannelKind.WORLD) {
            return groups.together(reader.world(), place.world());
        }
        if (channel.kind() == ChannelKind.LOCAL) {
            if (!reader.world().equals(place.world())) {
                return false;
            }
            double dx = reader.x() - place.x();
            double dy = reader.y() - place.y();
            double dz = reader.z() - place.z();
            return dx * dx + dy * dy + dz * dz <= (double) channel.radius() * channel.radius();
        }
        return true;
    }
}
