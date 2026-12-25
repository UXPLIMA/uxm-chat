package com.uxplima.chat.velocity;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import com.google.inject.Inject;
import com.uxplima.chat.protocol.Topics;
import com.uxplima.uxmlib.network.DirectBroker;
import com.uxplima.uxmlib.network.RedisNetworkBus;
import com.uxplima.uxmlib.redis.LettuceRedisBus;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.proxy.ProxyInitializeEvent;
import com.velocitypowered.api.event.proxy.ProxyShutdownEvent;
import com.velocitypowered.api.plugin.Plugin;
import com.velocitypowered.api.plugin.annotation.DataDirectory;
import com.velocitypowered.api.proxy.ProxyServer;
import com.velocitypowered.api.proxy.server.RegisteredServer;
import io.lettuce.core.RedisClient;
import org.bstats.velocity.Metrics;
import org.slf4j.Logger;

@Plugin(
        id = "uxmchat",
        name = "uxmChat",
        authors = {"UXPLIMA"})
public final class UxmChatVelocity {

    private static final int METRICS_ID = 36278;

    private final ProxyServer proxy;
    private final Logger logger;
    private final Path folder;
    private final Metrics.Factory metrics;
    private Optional<AutoCloseable> network = Optional.empty();

    @Inject
    public UxmChatVelocity(ProxyServer proxy, Logger logger, @DataDirectory Path folder, Metrics.Factory metrics) {
        this.proxy = Objects.requireNonNull(proxy, "proxy");
        this.logger = Objects.requireNonNull(logger, "logger");
        this.folder = Objects.requireNonNull(folder, "folder");
        this.metrics = Objects.requireNonNull(metrics, "metrics");
    }

    @Subscribe
    public void onInitialize(ProxyInitializeEvent event) {
        metrics.make(this, METRICS_ID);
        ProxySettings settings;
        try {
            settings = ProxySettings.load(folder);
        } catch (IOException | RuntimeException failed) {
            logger.error("plugins/uxmchat/config.conf could not be read; servers run alone until it can.", failed);
            return;
        }
        if (settings.mode().equals(ProxySettings.REDIS)) {
            joinRedis(settings);
        } else {
            startBroker(settings);
        }
    }

    private void joinRedis(ProxySettings settings) {
        try {
            RedisClient client = RedisClient.create(settings.redisUri());
            LettuceRedisBus redis;
            try {
                redis = new LettuceRedisBus(client, logger::warn);
            } catch (RuntimeException unreachable) {
                client.shutdown();
                throw unreachable;
            }
            RedisNetworkBus bus = new RedisNetworkBus(
                    DirectBroker.PROXY, Topics.REDIS_PREFIX, redis, System.getLogger("uxmChat.network"));
            network = Optional.of(() -> {
                bus.close();
                redis.close();
            });
            proxy.getEventManager().register(this, new RouteListener(bus));
            logger.info("The proxy joined the network through Redis.");
        } catch (RuntimeException failed) {
            logger.error(
                    "The proxy could not reach Redis at network.redis-uri; network join, switch and quit lines"
                            + " stay off until it can.",
                    failed);
        }
    }

    private void startBroker(ProxySettings settings) {
        try {
            List<String> servers = proxy.getAllServers().stream()
                    .map(RegisteredServer::getServerInfo)
                    .map(info -> info.getName())
                    .toList();
            Secrets.Result secrets = Secrets.load(folder, servers);
            secrets.skipped()
                    .forEach(name -> logger.warn(
                            "The server {} has a name no network id can be made from (letters, digits, _ and -,"
                                    + " at most 32). It is left off the network.",
                            name));
            if (secrets.grew()) {
                logger.info(
                        "New secrets were written to {}. Copy each into that server's network.secret.",
                        folder.resolve("secrets.conf"));
            }
            DirectBroker started = new DirectBroker(
                    settings.host(), settings.port(), secrets.secrets(), System.getLogger("uxmChat.network"));
            network = Optional.of(started);
            proxy.getEventManager().register(this, new RouteListener(started));
            logger.info(
                    "The network broker listens on {}:{} for {} servers.",
                    settings.host(),
                    started.port(),
                    secrets.secrets().size());
        } catch (IOException | RuntimeException failed) {
            logger.error("The network broker could not start; servers run alone until it does.", failed);
        }
    }

    @Subscribe
    public void onShutdown(ProxyShutdownEvent event) {
        network.ifPresent(open -> {
            try {
                open.close();
            } catch (Exception failed) {
                logger.warn("The network did not close cleanly", failed);
            }
        });
        network = Optional.empty();
    }
}
