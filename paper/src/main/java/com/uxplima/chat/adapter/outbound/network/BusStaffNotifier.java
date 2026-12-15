package com.uxplima.chat.adapter.outbound.network;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;

import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

import com.uxplima.chat.application.port.Chatter;
import com.uxplima.chat.application.port.Online;
import com.uxplima.chat.application.port.StaffNotifier;
import com.uxplima.chat.protocol.SimpleMessage;
import com.uxplima.chat.protocol.Topics;
import com.uxplima.uxmlib.text.Text;
import com.uxplima.uxmlib.text.message.MessageKey;
import com.uxplima.uxmlib.text.message.Messages;

public final class BusStaffNotifier implements StaffNotifier {

    private final Online online;
    private final Messages messages;
    private final Network network;
    private final Function<String, Optional<MessageKey>> keys;

    public BusStaffNotifier(
            Online online, Messages messages, Network network, Function<String, Optional<MessageKey>> keys) {
        this.online = Objects.requireNonNull(online, "online");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.network = Objects.requireNonNull(network, "network");
        this.keys = Objects.requireNonNull(keys, "keys");
        network.on(Topics.STAFF, frame -> heard(SimpleMessage.decode(frame.payload())));
    }

    @Override
    public void notify(String permission, MessageKey key, Map<String, String> values) {
        local(permission, key, values);
        network.publish(Topics.STAFF, new SimpleMessage("key", permission, key.path(), Network.pack(values)));
    }

    private void heard(SimpleMessage message) {
        keys.apply(message.text()).ifPresent(key -> local(message.subject(), key, Network.unpack(message.extra())));
    }

    private void local(String permission, MessageKey key, Map<String, String> values) {
        List<TagResolver> resolvers = new ArrayList<>();
        values.forEach((name, value) -> resolvers.add(Text.placeholder(name, value)));
        TagResolver[] array = resolvers.toArray(TagResolver[]::new);
        for (Chatter chatter : online.all()) {
            if (chatter.hasPermission(permission)) {
                messages.send(chatter.audience(), key, array);
            }
        }
    }
}
