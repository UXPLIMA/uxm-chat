package com.uxplima.chat.adapter.outbound.network;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;

import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

import com.uxplima.chat.application.chat.KeptLines;
import com.uxplima.chat.application.port.Online;
import com.uxplima.chat.application.port.PlayerNotices;
import com.uxplima.chat.application.port.Roster;
import com.uxplima.chat.application.text.Clicks;
import com.uxplima.chat.protocol.SimpleMessage;
import com.uxplima.chat.protocol.Topics;
import com.uxplima.uxmlib.text.Text;
import com.uxplima.uxmlib.text.message.MessageKey;
import com.uxplima.uxmlib.text.message.Messages;

public final class BusPlayerNotices implements PlayerNotices {

    private final Online online;
    private final Roster roster;
    private final Messages messages;
    private final Network network;
    private final Function<String, Optional<MessageKey>> keys;
    private final String server;

    public BusPlayerNotices(
            Online online,
            Roster roster,
            Messages messages,
            Network network,
            Function<String, Optional<MessageKey>> keys,
            String server) {
        this.online = Objects.requireNonNull(online, "online");
        this.roster = Objects.requireNonNull(roster, "roster");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.network = Objects.requireNonNull(network, "network");
        this.keys = Objects.requireNonNull(keys, "keys");
        this.server = Objects.requireNonNull(server, "server");
        network.on(Topics.NOTICE, frame -> heard(SimpleMessage.decode(frame.payload())));
    }

    @Override
    public void tell(UUID player, MessageKey key, Map<String, String> values) {
        if (local(player, key, values)) {
            return;
        }
        roster.byId(player)
                .filter(entry -> !entry.server().equals(server))
                .ifPresent(entry -> network.send(
                        entry.server(),
                        Topics.NOTICE,
                        new SimpleMessage("key", player.toString(), key.path(), Network.pack(values)).encode()));
    }

    private void heard(SimpleMessage message) {
        UUID player;
        try {
            player = UUID.fromString(message.subject());
        } catch (IllegalArgumentException unreadable) {
            return;
        }
        keys.apply(message.text()).ifPresent(key -> local(player, key, Network.unpack(message.extra())));
    }

    private boolean local(UUID player, MessageKey key, Map<String, String> values) {
        TagResolver[] resolvers = values.entrySet().stream()
                .map(value -> value.getKey().endsWith(Clicks.SUFFIX)
                        ? Clicks.run(value.getKey(), value.getValue())
                        : Text.placeholder(value.getKey(), value.getValue()))
                .toArray(TagResolver[]::new);
        return online.byId(player)
                .map(chatter -> {
                    KeptLines.send(messages, chatter, key, resolvers);
                    return true;
                })
                .orElse(false);
    }
}
