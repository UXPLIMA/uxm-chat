package com.uxplima.chat.discord;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.LinkedBlockingQueue;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import org.slf4j.Logger;

final class Webhooks implements AutoCloseable {

    private static final int BACKLOG = 200;
    private static final int USERNAME = 80;
    private static final int CONTENT = 2000;

    private final HttpClient http =
            HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    private final Logger logger;
    private final Map<String, BlockingQueue<String>> queues = new ConcurrentHashMap<>();
    private final List<Thread> workers = new CopyOnWriteArrayList<>();
    private volatile boolean open = true;

    Webhooks(Logger logger) {
        this.logger = Objects.requireNonNull(logger, "logger");
    }

    void post(String webhook, String username, String avatar, String content) {
        if (!open || content.isBlank()) {
            return;
        }
        if (!webhook.startsWith("https://")) {
            logger.warn("A webhook in discord.conf does not start with https:// and is skipped.");
            return;
        }
        JsonObject body = new JsonObject();
        body.addProperty("content", cut(content, CONTENT));
        if (!username.isBlank()) {
            body.addProperty("username", cut(username, USERNAME));
        }
        if (!avatar.isBlank()) {
            body.addProperty("avatar_url", avatar);
        }
        JsonObject mentions = new JsonObject();
        mentions.add("parse", new JsonArray());
        body.add("allowed_mentions", mentions);
        BlockingQueue<String> queue = queues.computeIfAbsent(webhook, this::start);
        if (!queue.offer(body.toString())) {
            logger.warn("Discord is far behind; a line for a webhook was dropped.");
        }
    }

    private BlockingQueue<String> start(String webhook) {
        BlockingQueue<String> queue = new LinkedBlockingQueue<>(BACKLOG);
        workers.add(Thread.ofVirtual().name("uxmchat-discord-webhook").start(() -> drain(webhook, queue)));
        return queue;
    }

    private void drain(String webhook, BlockingQueue<String> queue) {
        URI target = URI.create(webhook);
        try {
            while (open) {
                String body = queue.take();
                send(target, body);
            }
        } catch (InterruptedException stopped) {
            Thread.currentThread().interrupt();
        }
    }

    private void send(URI target, String body) throws InterruptedException {
        for (int attempt = 0; attempt < 3; attempt++) {
            HttpRequest request = HttpRequest.newBuilder(target)
                    .timeout(Duration.ofSeconds(15))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(body))
                    .build();
            try {
                HttpResponse<Void> response = http.send(request, HttpResponse.BodyHandlers.discarding());
                if (response.statusCode() == 429) {
                    double wait = response.headers()
                            .firstValue("Retry-After")
                            .map(Webhooks::seconds)
                            .orElse(1.0);
                    Thread.sleep((long) (Math.min(wait, 30.0) * 1000));
                    continue;
                }
                if (response.statusCode() >= 400) {
                    logger.warn("Discord refused a webhook post with status {}.", response.statusCode());
                }
                return;
            } catch (IOException failed) {
                logger.warn("A Discord webhook post failed: {}", failed.getMessage());
                Thread.sleep(1000);
            }
        }
    }

    private static double seconds(String written) {
        try {
            return Double.parseDouble(written);
        } catch (NumberFormatException unreadable) {
            return 1.0;
        }
    }

    private static String cut(String text, int max) {
        return text.length() <= max ? text : text.substring(0, max - 1) + ".";
    }

    @Override
    public void close() {
        open = false;
        workers.forEach(Thread::interrupt);
        workers.clear();
        queues.clear();
        http.shutdownNow();
    }
}
