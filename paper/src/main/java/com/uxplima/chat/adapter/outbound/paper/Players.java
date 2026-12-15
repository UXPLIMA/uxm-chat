package com.uxplima.chat.adapter.outbound.paper;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.Supplier;

import org.bukkit.Server;
import org.bukkit.entity.Player;

import net.kyori.adventure.text.Component;

import com.uxplima.chat.application.port.Chatter;
import com.uxplima.chat.application.port.Online;
import com.uxplima.uxmlib.bedrock.BedrockDetector;
import com.uxplima.uxmlib.scheduler.Scheduler;

public final class Players implements Online {

    private final Server server;
    private final Scheduler scheduler;
    private final BedrockDetector bedrock;
    private final Function<Chatter, List<String>> groups;
    private final Function<UUID, Optional<String>> nicks;
    private final java.util.function.BooleanSupplier proxyOnline;
    private volatile BiConsumer<UUID, Component> kept = (player, line) -> {};

    public Players(
            Server server,
            Scheduler scheduler,
            BedrockDetector bedrock,
            Function<Chatter, List<String>> groups,
            Function<UUID, Optional<String>> nicks,
            java.util.function.BooleanSupplier proxyOnline) {
        this.server = Objects.requireNonNull(server, "server");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.bedrock = Objects.requireNonNull(bedrock, "bedrock");
        this.groups = Objects.requireNonNull(groups, "groups");
        this.nicks = Objects.requireNonNull(nicks, "nicks");
        this.proxyOnline = Objects.requireNonNull(proxyOnline, "proxyOnline");
    }

    public void keep(BiConsumer<UUID, Component> kept) {
        this.kept = Objects.requireNonNull(kept, "kept");
    }

    void kept(UUID player, Component line) {
        kept.accept(player, line);
    }

    public Chatter of(Player player) {
        return new PaperChatter(player, scheduler, this);
    }

    @Override
    public Optional<Chatter> byId(UUID id) {
        return Optional.ofNullable(server.getPlayer(id)).map(this::of);
    }

    @Override
    public Optional<Chatter> byName(String name) {
        return Optional.ofNullable(server.getPlayerExact(name)).map(this::of);
    }

    @Override
    public Collection<Chatter> all() {
        List<Chatter> all = new ArrayList<>();
        for (Player player : server.getOnlinePlayers()) {
            all.add(of(player));
        }
        return all;
    }

    boolean bedrock(UUID id) {
        return bedrock.isBedrock(id);
    }

    boolean onlineMode() {
        return server.getOnlineMode() || proxyOnline.getAsBoolean();
    }

    List<String> groupsOf(Chatter chatter) {
        return groups.apply(chatter);
    }

    Optional<String> nickOf(UUID id) {
        return nicks.apply(id);
    }

    public Supplier<Collection<Chatter>> asSupplier() {
        return this::all;
    }
}
