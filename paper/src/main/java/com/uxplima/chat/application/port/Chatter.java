package com.uxplima.chat.application.port;

import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

import net.kyori.adventure.audience.Audience;

import com.uxplima.chat.domain.account.AccountKind;

public interface Chatter {

    UUID id();

    String name();

    String displayName();

    AccountKind kind();

    String world();

    default String gameMode() {
        return "";
    }

    double x();

    double y();

    double z();

    boolean hasPermission(String permission);

    List<String> groups();

    boolean vanished();

    boolean bedrock();

    java.time.Duration playtime();

    Audience audience();

    default void keep(net.kyori.adventure.text.Component line) {}

    <T> T onOwnThread(Supplier<T> work);
}
