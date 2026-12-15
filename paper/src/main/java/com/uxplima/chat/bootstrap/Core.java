package com.uxplima.chat.bootstrap;

import java.nio.file.Path;
import java.time.Clock;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.function.Supplier;

import org.bukkit.plugin.java.JavaPlugin;

import com.uxplima.chat.adapter.inbound.command.Replies;
import com.uxplima.chat.adapter.inbound.listener.SessionListener;
import com.uxplima.chat.adapter.outbound.PluginSettings;
import com.uxplima.chat.adapter.outbound.api.BukkitApiEvents;
import com.uxplima.chat.adapter.outbound.network.Network;
import com.uxplima.chat.adapter.outbound.network.NetworkRoster;
import com.uxplima.chat.adapter.outbound.paper.Effects;
import com.uxplima.chat.adapter.outbound.paper.Players;
import com.uxplima.chat.adapter.outbound.storage.Stores;
import com.uxplima.chat.application.port.Meta;
import com.uxplima.chat.application.text.Words;
import com.uxplima.uxmlib.command.annotation.ConfiguredCommands;
import com.uxplima.uxmlib.command.annotation.ParamResolvers;
import com.uxplima.uxmlib.config.HoconConfig;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.storage.sql.Database;
import com.uxplima.uxmlib.text.message.Messages;
import com.uxplima.uxmlib.text.style.Styler;
import org.slf4j.Logger;

record Core(
        JavaPlugin plugin,
        Scheduler scheduler,
        Clock clock,
        PluginSettings settings,
        Messages messages,
        Styler styler,
        Database database,
        Stores stores,
        Network network,
        Players players,
        NetworkRoster roster,
        Meta meta,
        Effects effects,
        SessionListener sessions,
        Replies replies,
        ConfiguredCommands commands,
        ParamResolvers resolvers,
        BukkitApiEvents api,
        Supplier<Set<Locale>> languages) {

    Core {
        Objects.requireNonNull(plugin, "plugin");
    }

    Logger logger() {
        return plugin.getSLF4JLogger();
    }

    Path folder() {
        return plugin.getDataFolder().toPath();
    }

    HoconConfig file(String name) {
        Path path = folder().resolve(name);
        if (!java.nio.file.Files.isRegularFile(path)) {
            plugin.saveResource(name, false);
        }
        return HoconConfig.load(path);
    }

    boolean on(String module) {
        return settings.current().on(module);
    }

    Words words() {
        return messages::expandLine;
    }

    Locale fallbackLocale() {
        return settings.current().defaultLocale();
    }

    String server() {
        return settings.current().serverName();
    }

    List<String> lines(String name) {
        Path path = folder().resolve(name);
        try {
            if (!java.nio.file.Files.isRegularFile(path) && plugin.getResource(name) != null) {
                plugin.saveResource(name, false);
            }
            if (!java.nio.file.Files.isRegularFile(path)) {
                return List.of();
            }
            return java.nio.file.Files.readAllLines(path).stream()
                    .map(String::strip)
                    .filter(line -> !line.isEmpty() && !line.startsWith("#"))
                    .toList();
        } catch (java.io.IOException unreadable) {
            logger().warn("Cannot read {}: {}", name, unreadable.getMessage());
            return List.of();
        }
    }
}
