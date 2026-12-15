package com.uxplima.chat.application.chat;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BiFunction;
import java.util.function.Supplier;

import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.gson.GsonComponentSerializer;

import com.uxplima.chat.application.message.ChatKeys;
import com.uxplima.chat.application.port.Chatter;
import com.uxplima.chat.application.port.LinePublisher;
import com.uxplima.chat.application.port.Online;
import com.uxplima.chat.application.text.Body;
import com.uxplima.chat.domain.channel.Channel;
import com.uxplima.chat.domain.line.ChatLine;
import com.uxplima.chat.domain.line.LineId;
import com.uxplima.chat.domain.settings.Toggle;
import com.uxplima.chat.protocol.LineMessage;
import com.uxplima.uxmlib.text.message.Messages;

public final class LineDelivery {

    private final Online online;
    private final ReaderBuffer buffer;
    private final MentionAlerts alerts;
    private final LinePublisher publisher;
    private final List<LineObserver> observers;
    private final Messages messages;
    private final Readers readers;
    private final Supplier<ChatRules> rules;
    private final com.uxplima.chat.application.port.SettingsStore settings;
    private final Supplier<Set<Locale>> languages;
    private final List<BiFunction<Chatter, Prepared, Component>> after = new CopyOnWriteArrayList<>();

    public LineDelivery(
            Online online,
            ReaderBuffer buffer,
            MentionAlerts alerts,
            LinePublisher publisher,
            List<LineObserver> observers,
            Messages messages,
            Readers readers,
            Supplier<ChatRules> rules,
            com.uxplima.chat.application.port.SettingsStore settings,
            Supplier<Set<Locale>> languages) {
        this.online = Objects.requireNonNull(online, "online");
        this.buffer = Objects.requireNonNull(buffer, "buffer");
        this.alerts = Objects.requireNonNull(alerts, "alerts");
        this.publisher = Objects.requireNonNull(publisher, "publisher");
        this.observers = Objects.requireNonNull(observers, "observers");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.readers = Objects.requireNonNull(readers, "readers");
        this.rules = Objects.requireNonNull(rules, "rules");
        this.settings = Objects.requireNonNull(settings, "settings");
        this.languages = Objects.requireNonNull(languages, "languages");
    }

    public void afterEachLine(BiFunction<Chatter, Prepared, Component> extra) {
        after.add(Objects.requireNonNull(extra, "extra"));
    }

    public Component drawnFor(Chatter reader, Prepared line) {
        Component drawn = line.forReader(messages.localeOf(reader.audience()), reader.bedrock());
        for (BiFunction<Chatter, Prepared, Component> extra : after) {
            drawn = drawn.append(extra.apply(reader, line));
        }
        return drawn;
    }

    public void remember(Chatter reader, Prepared line) {
        remember(reader.id(), line, drawnFor(reader, line));
    }

    public void send(Prepared line, List<Chatter> to) {
        for (Chatter reader : to) {
            Component drawn = drawnFor(reader, line);
            reader.audience().sendMessage(drawn);
            remember(reader.id(), line, drawn);
        }
    }

    public void sendShadowed(Chatter speaker, Prepared line) {
        Component drawn = line.forReader(messages.localeOf(speaker.audience()), speaker.bedrock());
        speaker.audience().sendMessage(drawn);
        remember(speaker.id(), line, drawn);
    }

    public void after(Chatter speaker, Prepared line, List<Chatter> to) {
        Channel channel = line.channel();
        for (Chatter reader : to) {
            if (!reader.id().equals(speaker.id())) {
                sound(reader, channel);
            }
        }
        alertMentions(line, to);
        if (channel.isNetwork()) {
            publisher.publish(toMessage(line, languages.get()));
        }
        observers.forEach(observer -> observer.delivered(line, to, true));
        if (rules.get().nobodyHeard() && to.size() <= 1 && !channel.isNetwork()) {
            messages.send(speaker.audience(), ChatKeys.NOBODY_HEARD);
        }
    }

    public void receive(LineMessage message) {
        ChatRules current = rules.get();
        Optional<Channel> channel = current.channels().byName(message.channel());
        if (channel.isEmpty()) {
            return;
        }
        GsonComponentSerializer json = GsonComponentSerializer.gson();
        Map<String, Drawings.Drawn> byLanguage = new LinkedHashMap<>();
        message.languages()
                .forEach((language, drawing) -> byLanguage.put(
                        language,
                        new Drawings.Drawn(
                                json.deserialize(drawing.javaJson()), json.deserialize(drawing.bedrockJson()))));
        Drawings drawings = Drawings.received(
                new Drawings.Drawn(json.deserialize(message.javaJson()), json.deserialize(message.bedrockJson())),
                byLanguage);
        ChatLine line = new ChatLine(
                new LineId(message.lineId()),
                message.sender(),
                message.senderName(),
                channel.get().id(),
                message.plain(),
                "",
                "",
                0,
                0,
                0,
                Instant.ofEpochMilli(message.sentAt()));
        Mentions.Found mentions = new Mentions.Found(
                List.of(), new java.util.LinkedHashSet<>(message.mentioned()), message.here(), message.everyone());
        Prepared prepared = new Prepared(
                line, channel.get(), new Body(message.plain(), List.of(), message.plain()), drawings, mentions);
        List<Chatter> to =
                readers.of(channel.get(), current.channels(), message.sender(), null, current.worlds()).stream()
                        .filter(reader -> !reader.id().equals(message.sender()))
                        .toList();
        send(prepared, to);
        for (Chatter reader : to) {
            sound(reader, channel.get());
        }
        alertMentions(prepared, to);
        observers.forEach(observer -> observer.delivered(prepared, to, false));
    }

    public static LineMessage toMessage(Prepared line, Set<Locale> languages) {
        GsonComponentSerializer json = GsonComponentSerializer.gson();
        Map<String, LineMessage.Drawing> drawn = new LinkedHashMap<>();
        line.drawings()
                .all(languages)
                .forEach((language, drawing) -> drawn.put(
                        language,
                        new LineMessage.Drawing(json.serialize(drawing.java()), json.serialize(drawing.bedrock()))));
        return new LineMessage(
                line.line().id().value(),
                line.line().sender(),
                line.line().senderName(),
                line.channel().id().value(),
                json.serialize(line.java()),
                json.serialize(line.bedrock()),
                line.body().plain(),
                line.mentionedPlayers(),
                line.mentions().here(),
                line.mentions().everyone(),
                line.line().sentAt().toEpochMilli(),
                drawn);
    }

    private void alertMentions(Prepared line, List<Chatter> to) {
        Mentions.Found found = line.mentions();
        UUID speaker = line.line().sender();
        for (Chatter reader : to) {
            if (found.everyone() || found.here() || found.players().contains(reader.id())) {
                alerts.alert(
                        reader,
                        speaker,
                        line.line().senderName(),
                        line.channel().id().value());
            }
        }
        for (UUID mentioned : found.players()) {
            if (to.stream().noneMatch(reader -> reader.id().equals(mentioned))) {
                online.byId(mentioned)
                        .ifPresent(reader -> alerts.alert(
                                reader,
                                speaker,
                                line.line().senderName(),
                                line.channel().id().value()));
            }
        }
    }

    private void sound(Chatter reader, Channel channel) {
        if (channel.sound().isEmpty() || !settings.settingsOf(reader.id()).isOn(Toggle.SOUNDS)) {
            return;
        }
        reader.audience().playSound(Sound.sound(Key.key(channel.sound()), Sound.Source.MASTER, 0.5f, 1f));
    }

    private void remember(UUID reader, Prepared line, Component drawn) {
        buffer.add(
                reader,
                new ReaderBuffer.Entry(
                        line.line().id(),
                        line.line().sender(),
                        line.line().senderName(),
                        line.body().plain(),
                        drawn));
    }
}
