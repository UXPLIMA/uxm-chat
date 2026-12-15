package com.uxplima.chat.adapter.outbound.paper;

import java.lang.reflect.Method;
import java.util.Objects;
import java.util.UUID;

import org.bukkit.Server;
import org.bukkit.entity.Player;

import com.uxplima.chat.application.port.AuthGate;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;

public final class LoginPlugins implements AuthGate {

    private final Server server;
    private final Logger logger;
    private final @Nullable Probe probe;
    private volatile boolean warned;

    @FunctionalInterface
    private interface Probe {
        boolean in(Player player) throws ReflectiveOperationException;
    }

    public LoginPlugins(Server server, Logger logger) {
        this.server = Objects.requireNonNull(server, "server");
        this.logger = Objects.requireNonNull(logger, "logger");
        this.probe = find();
    }

    public String source() {
        if (server.getPluginManager().isPluginEnabled("AuthMe")) {
            return "AuthMe";
        }
        if (server.getPluginManager().isPluginEnabled("nLogin")) {
            return "nLogin";
        }
        if (server.getPluginManager().isPluginEnabled("LibreLogin")) {
            return "LibreLogin";
        }
        return "none";
    }

    @Override
    public boolean loggedIn(UUID id) {
        Probe asking = probe;
        Player player = server.getPlayer(id);
        if (asking == null || player == null) {
            return true;
        }
        try {
            return asking.in(player);
        } catch (ReflectiveOperationException | RuntimeException broken) {
            if (!warned) {
                warned = true;
                logger.warn(
                        "Cannot ask {} whether a player logged in; chat stays open: {}", source(), broken.toString());
            }
            return true;
        }
    }

    private @Nullable Probe find() {
        try {
            if (server.getPluginManager().isPluginEnabled("AuthMe")) {
                Class<?> api = Class.forName("fr.xephi.authme.api.v3.AuthMeApi");
                Object instance = api.getMethod("getInstance").invoke(null);
                Method check = api.getMethod("isAuthenticated", Player.class);
                return player -> (boolean) check.invoke(instance, player);
            }
            if (server.getPluginManager().isPluginEnabled("nLogin")) {
                Class<?> api = Class.forName("com.nickuc.login.api.nLoginAPI");
                Object instance = api.getMethod("getApi").invoke(null);
                Method check = api.getMethod("isAuthenticated", String.class);
                return player -> (boolean) check.invoke(instance, player.getName());
            }
            if (server.getPluginManager().isPluginEnabled("LibreLogin")) {
                Object plugin = Objects.requireNonNull(server.getPluginManager().getPlugin("LibreLogin"));
                Object api = plugin.getClass().getMethod("getLibreLogin").invoke(plugin);
                Object authorization =
                        api.getClass().getMethod("getAuthorizationProvider").invoke(api);
                Method check = authorization.getClass().getMethod("isAuthorized", Object.class);
                return player -> (boolean) check.invoke(authorization, player);
            }
        } catch (ReflectiveOperationException | RuntimeException | LinkageError unknown) {
            logger.warn("A login plugin is installed but its API is not the one this plugin knows; chat stays open.");
        }
        return null;
    }
}
