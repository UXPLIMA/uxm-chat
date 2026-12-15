package com.uxplima.chat.adapter.outbound.network;

import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;

import com.uxplima.chat.application.port.LinePublisher;
import com.uxplima.chat.protocol.LineMessage;
import com.uxplima.chat.protocol.SimpleMessage;
import com.uxplima.chat.protocol.Topics;
import com.uxplima.uxmlib.network.Bus;
import com.uxplima.uxmlib.network.Frame;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;

public final class Network implements LinePublisher {

    private final @Nullable Bus bus;
    private final Logger logger;

    public Network(@Nullable Bus bus, Logger logger) {
        this.bus = bus;
        this.logger = Objects.requireNonNull(logger, "logger");
    }

    public static Network single(Logger logger) {
        return new Network(null, logger);
    }

    public boolean connected() {
        return bus != null;
    }

    public boolean healthy() {
        return bus == null || bus.healthy();
    }

    public String serverId(String fallback) {
        return bus == null ? fallback : bus.serverId();
    }

    @Override
    public void publish(LineMessage line) {
        publish(Topics.LINE, line.encode());
    }

    public void publish(String topic, byte[] payload) {
        if (bus != null) {
            bus.publish(topic, payload);
        }
    }

    public void send(String server, String topic, byte[] payload) {
        if (bus != null) {
            bus.send(server, topic, payload);
        }
    }

    public void publish(String topic, SimpleMessage message) {
        publish(topic, message.encode());
    }

    public void on(String topic, Consumer<Frame> handler) {
        if (bus == null) {
            return;
        }
        bus.subscribe(topic, frame -> {
            try {
                handler.accept(frame);
            } catch (RuntimeException broken) {
                logger.warn("A {} message from {} could not be handled: {}", topic, frame.origin(), broken.toString());
            }
        });
    }

    public void close() {
        if (bus != null) {
            bus.close();
        }
    }

    private static final String KEY_END = String.valueOf((char) 1);
    private static final String PAIR_END = String.valueOf((char) 2);

    static String pack(Map<String, String> values) {
        StringBuilder out = new StringBuilder();
        values.forEach((key, value) ->
                out.append(clean(key)).append(KEY_END).append(clean(value)).append(PAIR_END));
        return out.toString();
    }

    static Map<String, String> unpack(String packed) {
        Map<String, String> values = new java.util.LinkedHashMap<>();
        for (String pair : packed.split(PAIR_END, -1)) {
            int split = pair.indexOf(KEY_END);
            if (split > 0) {
                values.put(pair.substring(0, split), pair.substring(split + 1));
            }
        }
        return values;
    }

    private static String clean(String text) {
        return text.replace(KEY_END, "").replace(PAIR_END, "");
    }
}
