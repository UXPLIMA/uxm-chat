package com.uxplima.chat.velocity;

import java.util.Objects;

import com.uxplima.chat.protocol.RouteMessage;
import com.uxplima.chat.protocol.Topics;
import com.uxplima.uxmlib.network.Bus;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.connection.DisconnectEvent;
import com.velocitypowered.api.event.player.ServerConnectedEvent;
import com.velocitypowered.api.proxy.Player;

final class RouteListener {

    private final Bus bus;

    RouteListener(Bus bus) {
        this.bus = Objects.requireNonNull(bus, "bus");
    }

    @Subscribe
    public void onConnected(ServerConnectedEvent event) {
        Player player = event.getPlayer();
        String to = Secrets.idOf(event.getServer().getServerInfo().getName());
        String from = event.getPreviousServer()
                .map(server -> Secrets.idOf(server.getServerInfo().getName()))
                .orElse("");
        String kind = from.isEmpty() ? RouteMessage.JOIN : RouteMessage.SWITCH;
        publish(new RouteMessage(kind, player.getUniqueId(), player.getUsername(), from, to, "", ""));
    }

    @Subscribe
    public void onDisconnect(DisconnectEvent event) {
        if (event.getLoginStatus() != DisconnectEvent.LoginStatus.SUCCESSFUL_LOGIN) {
            return;
        }
        Player player = event.getPlayer();
        player.getCurrentServer()
                .ifPresent(server -> publish(new RouteMessage(
                        RouteMessage.QUIT,
                        player.getUniqueId(),
                        player.getUsername(),
                        Secrets.idOf(server.getServerInfo().getName()),
                        "",
                        "",
                        "")));
    }

    private void publish(RouteMessage message) {
        bus.publish(Topics.ROUTE, message.encode());
    }
}
