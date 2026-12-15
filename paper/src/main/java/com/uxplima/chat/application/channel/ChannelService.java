package com.uxplima.chat.application.channel;

import java.time.Duration;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

import com.uxplima.chat.application.Reply;
import com.uxplima.chat.application.chat.Durations;
import com.uxplima.chat.application.message.ChatKeys;
import com.uxplima.chat.application.port.Chatter;
import com.uxplima.chat.application.port.MembershipStore;
import com.uxplima.chat.application.text.Worded;
import com.uxplima.chat.domain.channel.Channel;
import com.uxplima.chat.domain.channel.ChannelCatalog;
import com.uxplima.chat.domain.channel.ChannelId;
import com.uxplima.chat.domain.channel.Membership;
import com.uxplima.uxmlib.text.Text;

public final class ChannelService {

    private final ChannelDirectory directory;
    private final MembershipStore memberships;

    public ChannelService(ChannelDirectory directory, MembershipStore memberships) {
        this.directory = Objects.requireNonNull(directory, "directory");
        this.memberships = Objects.requireNonNull(memberships, "memberships");
    }

    public Membership membership(Chatter chatter) {
        ChannelCatalog catalog = directory.current();
        return memberships.membershipOf(chatter.id()).orElseGet(() -> starting(chatter, catalog));
    }

    public void settle(Chatter chatter) {
        ChannelCatalog catalog = directory.current();
        Membership membership = membership(chatter);
        Set<ChannelId> listening = new LinkedHashSet<>(membership.listening());
        for (Channel channel : catalog.all()) {
            if (channel.autoJoin() && mayRead(chatter, channel) && autoAllowed(chatter, channel)) {
                listening.add(channel.id());
            }
        }
        listening.removeIf(id -> catalog.byId(id).isEmpty());
        ChannelId active = catalog.byId(membership.active()).isPresent() ? membership.active() : catalog.fallbackId();
        Membership settled = new Membership(active, listening);
        if (!settled.equals(membership)
                || memberships.membershipOf(chatter.id()).isEmpty()) {
            memberships.saveMembership(chatter.id(), settled);
        }
    }

    public Reply switchTo(Chatter chatter, String name) {
        Optional<Channel> found = find(name);
        if (found.isEmpty()) {
            return unknown(name);
        }
        Channel channel = found.get();
        if (!mayRead(chatter, channel) || !maySend(chatter, channel)) {
            return Reply.of(ChatKeys.NO_SEND, new Worded("channel", channel.displayName()));
        }
        memberships.saveMembership(chatter.id(), membership(chatter).switchTo(channel.id()));
        return Reply.of(ChatKeys.CHANNEL_SWITCHED, new Worded("channel", channel.displayName()));
    }

    public Reply join(Chatter chatter, String name) {
        Optional<Channel> found = find(name);
        if (found.isEmpty()) {
            return unknown(name);
        }
        Channel channel = found.get();
        if (!mayRead(chatter, channel)) {
            return Reply.of(ChatKeys.CHANNEL_NO_READ, new Worded("channel", channel.displayName()));
        }
        memberships.saveMembership(chatter.id(), membership(chatter).listen(channel.id()));
        return Reply.of(ChatKeys.CHANNEL_JOINED, new Worded("channel", channel.displayName()));
    }

    public Reply leave(Chatter chatter, String name) {
        Optional<Channel> found = find(name);
        if (found.isEmpty()) {
            return unknown(name);
        }
        Channel channel = found.get();
        ChannelCatalog catalog = directory.current();
        if (channel.id().equals(catalog.fallbackId())) {
            return Reply.of(ChatKeys.CHANNEL_CANNOT_LEAVE);
        }
        memberships.saveMembership(chatter.id(), membership(chatter).leave(channel.id(), catalog.fallbackId()));
        return Reply.of(ChatKeys.CHANNEL_LEFT, new Worded("channel", channel.displayName()));
    }

    public List<Channel> readable(Chatter chatter) {
        return directory.current().all().stream()
                .filter(channel -> mayRead(chatter, channel))
                .toList();
    }

    public ChatKeys stateOf(Chatter chatter, Channel channel) {
        Membership membership = membership(chatter);
        if (membership.active().equals(channel.id())) {
            return ChatKeys.CHANNEL_STATE_ACTIVE;
        }
        return membership.hears(channel.id()) ? ChatKeys.CHANNEL_STATE_LISTENING : ChatKeys.CHANNEL_STATE_AVAILABLE;
    }

    public Reply lock(String name, boolean locked) {
        Optional<Channel> found = find(name);
        if (found.isEmpty()) {
            return unknown(name);
        }
        directory.save(found.get().withLocked(locked));
        return Reply.of(
                locked ? ChatKeys.CHANNEL_LOCK : ChatKeys.CHANNEL_UNLOCK,
                new Worded("channel", found.get().displayName()));
    }

    public Reply slowmode(String name, Duration pause) {
        Optional<Channel> found = find(name);
        if (found.isEmpty()) {
            return unknown(name);
        }
        directory.save(found.get().withSlowmode(pause));
        return Reply.of(
                ChatKeys.CHANNEL_SLOWMODE_SET,
                new Worded("channel", found.get().displayName()),
                Text.placeholder("time", pause.isZero() ? "0" : Durations.of(pause)));
    }

    public Reply force(Chatter target, String name) {
        Optional<Channel> found = find(name);
        if (found.isEmpty()) {
            return unknown(name);
        }
        memberships.saveMembership(
                target.id(),
                membership(target).listen(found.get().id()).switchTo(found.get().id()));
        return Reply.of(
                ChatKeys.CHANNEL_FORCED,
                Text.placeholder("player", target.name()),
                new Worded("channel", found.get().displayName()));
    }

    public Reply kick(Chatter target, String name) {
        Optional<Channel> found = find(name);
        if (found.isEmpty()) {
            return unknown(name);
        }
        ChannelCatalog catalog = directory.current();
        memberships.saveMembership(
                target.id(), membership(target).leave(found.get().id(), catalog.fallbackId()));
        return Reply.of(
                ChatKeys.CHANNEL_KICKED,
                Text.placeholder("player", target.name()),
                new Worded("channel", found.get().displayName()));
    }

    public Optional<Channel> find(String name) {
        ChannelCatalog catalog = directory.current();
        return catalog.byName(name).or(() -> catalog.byShortcut(name));
    }

    public static boolean mayRead(Chatter chatter, Channel channel) {
        return channel.readPermission().isEmpty() || chatter.hasPermission(channel.readPermission());
    }

    public static boolean maySend(Chatter chatter, Channel channel) {
        return channel.sendPermission().isEmpty() || chatter.hasPermission(channel.sendPermission());
    }

    private static boolean autoAllowed(Chatter chatter, Channel channel) {
        return channel.autoJoinPermission().isEmpty() || chatter.hasPermission(channel.autoJoinPermission());
    }

    private Membership starting(Chatter chatter, ChannelCatalog catalog) {
        Set<ChannelId> listening = new LinkedHashSet<>();
        for (Channel channel : catalog.all()) {
            if (channel.autoJoin() && mayRead(chatter, channel) && autoAllowed(chatter, channel)) {
                listening.add(channel.id());
            }
        }
        return new Membership(catalog.fallbackId(), listening);
    }

    private static Reply unknown(String name) {
        return Reply.of(ChatKeys.CHANNEL_UNKNOWN, Text.placeholder("input", name));
    }
}
