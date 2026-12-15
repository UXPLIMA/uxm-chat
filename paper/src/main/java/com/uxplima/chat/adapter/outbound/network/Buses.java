package com.uxplima.chat.adapter.outbound.network;

import java.util.Objects;
import java.util.function.Consumer;

import com.uxplima.chat.protocol.Topics;
import com.uxplima.uxmlib.network.Bus;
import com.uxplima.uxmlib.network.DirectBus;
import com.uxplima.uxmlib.network.Frame;
import com.uxplima.uxmlib.network.RedisNetworkBus;
import com.uxplima.uxmlib.redis.LettuceRedisBus;
import io.lettuce.core.RedisClient;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;

public final class Buses {

    private static final String TRANSPORTS = "io.lettuce.core.resource.Transports";

    public record Settings(String mode, String serverId, String host, int port, String secret, String redisUri) {

        public Settings {
            Objects.requireNonNull(mode, "mode");
            Objects.requireNonNull(serverId, "serverId");
            Objects.requireNonNull(host, "host");
            Objects.requireNonNull(secret, "secret");
            Objects.requireNonNull(redisUri, "redisUri");
        }
    }

    private Buses() {}

    public static @Nullable Bus open(Settings settings, Logger logger) {
        System.Logger log = System.getLogger("uxmChat.network");
        return switch (settings.mode()) {
            case "direct" -> {
                if (settings.secret().isBlank()) {
                    logger.error("network.mode is direct but network.secret is empty. Copy this server's secret from"
                            + " the proxy's plugins/uxmchat/secrets.conf. The server runs alone until then.");
                    yield null;
                }
                yield new DirectBus(settings.serverId(), settings.host(), settings.port(), settings.secret(), log);
            }
            case "redis" -> {
                quietTransports();
                RedisClient client = RedisClient.create(settings.redisUri());
                LettuceRedisBus redis = new LettuceRedisBus(client, line -> logger.warn(line));
                yield new OwnedRedis(new RedisNetworkBus(settings.serverId(), Topics.REDIS_PREFIX, redis, log), redis);
            }
            default -> null;
        };
    }

    private static void quietTransports() {
        try {
            Class<?> level = Class.forName("org.apache.logging.log4j.Level");
            Class.forName("org.apache.logging.log4j.core.config.Configurator")
                    .getMethod("setLevel", String.class, level)
                    .invoke(null, TRANSPORTS, level.getField("ERROR").get(null));
        } catch (ReflectiveOperationException | LinkageError absent) {
            // ignored
        }
    }

    private record OwnedRedis(RedisNetworkBus bus, LettuceRedisBus redis) implements Bus {

        @Override
        public String serverId() {
            return bus.serverId();
        }

        @Override
        public void publish(String topic, byte[] payload) {
            bus.publish(topic, payload);
        }

        @Override
        public void send(String server, String topic, byte[] payload) {
            bus.send(server, topic, payload);
        }

        @Override
        public void subscribe(String topic, Consumer<Frame> handler) {
            bus.subscribe(topic, handler);
        }

        @Override
        public boolean healthy() {
            return bus.healthy();
        }

        @Override
        public void close() {
            bus.close();
            redis.close();
        }
    }
}
