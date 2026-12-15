package com.uxplima.chat.adapter.outbound.paper;

import java.lang.reflect.Method;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import org.bukkit.Server;
import org.bukkit.plugin.Plugin;

import com.uxplima.chat.application.port.MuteProvider;
import com.uxplima.uxmlib.scheduler.Scheduler;
import org.slf4j.Logger;

public final class PunishmentPlugins {

    private PunishmentPlugins() {}

    public static List<CachedMutes> find(Server server, Scheduler scheduler, Logger logger, Clock clock) {
        List<CachedMutes> found = new ArrayList<>();
        if (enabled(server, "uxmEssentials") && uxmEssentialsModerates(logger)) {
            found.add(new CachedMutes(
                    "uxmEssentials",
                    PunishmentPlugins::uxmEssentials,
                    "tempmute {player} {seconds}s {reason}",
                    server,
                    scheduler,
                    logger,
                    clock));
        }
        if (enabled(server, "LiteBans")) {
            found.add(new CachedMutes(
                    "LiteBans",
                    PunishmentPlugins::liteBans,
                    "tempmute {player} {seconds}s {reason}",
                    server,
                    scheduler,
                    logger,
                    clock));
        }
        if (enabled(server, "LibertyBans")) {
            found.add(new CachedMutes(
                    "LibertyBans",
                    player -> Optional.empty(),
                    "mute {player} {seconds}s {reason}",
                    server,
                    scheduler,
                    logger,
                    clock));
        }
        if (enabled(server, "AdvancedBan")) {
            found.add(new CachedMutes(
                    "AdvancedBan",
                    PunishmentPlugins::advancedBan,
                    "tempmute {player} {seconds}s {reason}",
                    server,
                    scheduler,
                    logger,
                    clock));
        }
        Plugin essentials = server.getPluginManager().getPlugin("Essentials");
        if (essentials != null && essentials.isEnabled()) {
            found.add(new CachedMutes(
                    "Essentials",
                    player -> essentialsX(essentials, player),
                    "mute {player} {seconds}s {reason}",
                    server,
                    scheduler,
                    logger,
                    clock));
        }
        return found;
    }

    public static List<MuteProvider> asProviders(List<CachedMutes> found) {
        return List.copyOf(found);
    }

    private static boolean enabled(Server server, String name) {
        return server.getPluginManager().isPluginEnabled(name);
    }

    private static boolean uxmEssentialsModerates(Logger logger) {
        try {
            return uxmEssentialsModeration().isPresent();
        } catch (ReflectiveOperationException | LinkageError | ClassCastException unreadable) {
            logger.warn("Could not ask uxmEssentials whether it moderates; its mutes are not read", unreadable);
            return false;
        }
    }

    private static Optional<?> uxmEssentialsModeration() throws ReflectiveOperationException {
        Class<?> apiType = Class.forName("com.uxplima.uxmessentials.api.bukkit.UxmEssentialsApi");
        Object api = apiType.getMethod("get").invoke(null);
        return api == null
                ? Optional.empty()
                : (Optional<?>) apiType.getMethod("moderation").invoke(api);
    }

    private static Optional<MuteProvider.Mute> uxmEssentials(UUID player) throws ReflectiveOperationException {
        Optional<?> query = uxmEssentialsModeration();
        if (query.isEmpty()) {
            return Optional.empty();
        }
        Class<?> queryType = Class.forName("com.uxplima.uxmessentials.api.query.UxmModerationQuery");
        CompletableFuture<?> future =
                (CompletableFuture<?>) queryType.getMethod("mute", UUID.class).invoke(query.get(), player);
        Optional<?> sanction;
        try {
            sanction = (Optional<?>) future.get(5, TimeUnit.SECONDS);
        } catch (java.util.concurrent.ExecutionException | java.util.concurrent.TimeoutException failed) {
            throw new ReflectiveOperationException("uxmEssentials did not answer", failed);
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            return Optional.empty();
        }
        if (sanction.isEmpty()) {
            return Optional.empty();
        }
        Object held = sanction.get();
        Class<?> sanctionType = Class.forName("com.uxplima.uxmessentials.api.view.UxmSanction");
        Optional<?> reason = (Optional<?>) sanctionType.getMethod("reason").invoke(held);
        Optional<?> expires = (Optional<?>) sanctionType.getMethod("expiresAt").invoke(held);
        return Optional.of(new MuteProvider.Mute(
                expires.map(Instant.class::cast), reason.map(String::valueOf).orElse("")));
    }

    private static Optional<MuteProvider.Mute> liteBans(UUID player) throws ReflectiveOperationException {
        Class<?> database = Class.forName("litebans.api.Database");
        Object instance = database.getMethod("get").invoke(null);
        Method muted = database.getMethod("isPlayerMuted", UUID.class, String.class);
        boolean is = (boolean) muted.invoke(instance, player, null);
        return is ? Optional.of(new MuteProvider.Mute(Optional.empty(), "")) : Optional.empty();
    }

    private static Optional<MuteProvider.Mute> advancedBan(UUID player) throws ReflectiveOperationException {
        Class<?> manager = Class.forName("me.leoko.advancedban.manager.PunishmentManager");
        Object instance = manager.getMethod("get").invoke(null);
        Method getMute = manager.getMethod("getMute", String.class);
        Object punishment = getMute.invoke(instance, player.toString().replace("-", ""));
        if (punishment == null) {
            punishment = getMute.invoke(instance, player.toString());
        }
        if (punishment == null) {
            return Optional.empty();
        }
        long end = (long) punishment.getClass().getMethod("getEnd").invoke(punishment);
        Object reason = punishment.getClass().getMethod("getReason").invoke(punishment);
        return Optional.of(new MuteProvider.Mute(
                end <= 0 ? Optional.empty() : Optional.of(Instant.ofEpochMilli(end)),
                reason == null ? "" : reason.toString()));
    }

    private static Optional<MuteProvider.Mute> essentialsX(Plugin essentials, UUID player)
            throws ReflectiveOperationException {
        Object user = essentials.getClass().getMethod("getUser", UUID.class).invoke(essentials, player);
        if (user == null || !(boolean) user.getClass().getMethod("isMuted").invoke(user)) {
            return Optional.empty();
        }
        long timeout = (long) user.getClass().getMethod("getMuteTimeout").invoke(user);
        Object reason = user.getClass().getMethod("getMuteReason").invoke(user);
        return Optional.of(new MuteProvider.Mute(
                timeout <= 0 ? Optional.empty() : Optional.of(Instant.ofEpochMilli(timeout)),
                Objects.toString(reason, "")));
    }
}
