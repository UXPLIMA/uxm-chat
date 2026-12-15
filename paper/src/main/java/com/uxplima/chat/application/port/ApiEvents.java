package com.uxplima.chat.application.port;

import java.util.Optional;
import java.util.UUID;

import net.kyori.adventure.text.Component;

public interface ApiEvents {

    ApiEvents NONE = new ApiEvents() {
        @Override
        public Optional<String> beforeLine(Chatter speaker, String channel, String text) {
            return Optional.of(text);
        }

        @Override
        public void privateMessage(Chatter sender, String toName, String text) {}

        @Override
        public void serverLine(String kind, UUID player, String name, Component line) {}

        @Override
        public void staffAction(String staff, String action, String target, String detail) {}
    };

    Optional<String> beforeLine(Chatter speaker, String channel, String text);

    void privateMessage(Chatter sender, String toName, String text);

    void serverLine(String kind, UUID player, String name, Component line);

    void staffAction(String staff, String action, String target, String detail);
}
