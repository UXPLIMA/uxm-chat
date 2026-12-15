package com.uxplima.chat.adapter.outbound.network;

import java.time.Instant;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.uxplima.chat.application.game.ChatGames;
import com.uxplima.chat.application.port.GameBus;
import com.uxplima.chat.domain.game.GameKind;
import com.uxplima.chat.domain.game.Round;
import com.uxplima.chat.protocol.SimpleMessage;
import com.uxplima.chat.protocol.Topics;
import com.uxplima.uxmlib.scheduler.Scheduler;

public final class BusGames implements GameBus {

    private final Network network;
    private final Supplier<String> host;

    public BusGames(Network network, Supplier<String> host) {
        this.network = Objects.requireNonNull(network, "network");
        this.host = Objects.requireNonNull(host, "host");
    }

    public void listen(ChatGames games, Scheduler scheduler) {
        network.on(Topics.GAME, frame -> {
            SimpleMessage message = SimpleMessage.decode(frame.payload());
            UUID round = UUID.fromString(message.subject());
            if (!message.kind().equals("claim") && !frame.origin().equals(host.get())) {
                return;
            }
            switch (message.kind()) {
                case "start" -> {
                    Round decoded = decode(round, message.text());
                    scheduler.async(() -> games.started(decoded));
                }
                case "claim" -> {
                    String text = message.text();
                    int space = text.indexOf(' ');
                    UUID player = UUID.fromString(space < 0 ? text : text.substring(0, space));
                    String name = space < 0 ? "" : text.substring(space + 1);
                    scheduler.async(() -> games.claimed(round, player, name));
                }
                case "won" -> {
                    JsonObject json = JsonParser.parseString(message.text()).getAsJsonObject();
                    scheduler.async(() -> games.won(
                            round,
                            UUID.fromString(json.get("player").getAsString()),
                            json.get("name").getAsString(),
                            json.get("answer").getAsString(),
                            json.get("millis").getAsLong(),
                            json.get("continuing").getAsBoolean()));
                }
                case "end" -> scheduler.async(() -> games.ended(round, message.text()));
                default -> {}
            }
        });
    }

    @Override
    public void started(Round round) {
        network.publish(Topics.GAME, new SimpleMessage("start", round.id().toString(), encode(round), ""));
    }

    @Override
    public void claim(UUID round, UUID player, String name) {
        network.send(
                host.get(),
                Topics.GAME,
                new SimpleMessage("claim", round.toString(), player + " " + name, "").encode());
    }

    @Override
    public void won(UUID round, UUID player, String name, String answer, long millis, boolean continuing) {
        JsonObject json = new JsonObject();
        json.addProperty("player", player.toString());
        json.addProperty("name", name);
        json.addProperty("answer", answer);
        json.addProperty("millis", millis);
        json.addProperty("continuing", continuing);
        network.publish(Topics.GAME, new SimpleMessage("won", round.toString(), json.toString(), ""));
    }

    @Override
    public void ended(UUID round, String answer) {
        network.publish(Topics.GAME, new SimpleMessage("end", round.toString(), answer, ""));
    }

    private static String encode(Round round) {
        JsonObject json = new JsonObject();
        json.addProperty("kind", round.kind().name());
        JsonObject prompts = new JsonObject();
        round.prompts().forEach(prompts::addProperty);
        json.add("prompts", prompts);
        JsonArray answers = new JsonArray();
        round.answers().forEach(answers::add);
        json.add("answers", answers);
        json.addProperty("until", round.until().toEpochMilli());
        return json.toString();
    }

    private static Round decode(UUID id, String body) {
        JsonObject json = JsonParser.parseString(body).getAsJsonObject();
        Map<String, String> prompts = new HashMap<>();
        json.getAsJsonObject("prompts")
                .entrySet()
                .forEach(entry -> prompts.put(entry.getKey(), entry.getValue().getAsString()));
        Set<String> answers = new HashSet<>();
        json.getAsJsonArray("answers").forEach(element -> answers.add(element.getAsString()));
        return new Round(
                id,
                GameKind.valueOf(json.get("kind").getAsString()),
                prompts,
                answers,
                Instant.ofEpochMilli(json.get("until").getAsLong()),
                true);
    }
}
