package com.uxplima.chat.adapter.inbound.listener;

import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.command.UnknownCommandEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerAdvancementDoneEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerKickEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

import com.uxplima.chat.adapter.outbound.paper.Players;
import com.uxplima.chat.application.events.EventBook;
import com.uxplima.chat.application.events.EventLines;
import com.uxplima.chat.application.port.ApiEvents;
import com.uxplima.chat.application.port.Chatter;
import com.uxplima.chat.application.port.SettingsStore;
import com.uxplima.chat.domain.settings.Toggle;
import com.uxplima.uxmlib.text.Text;
import com.uxplima.uxmlib.text.message.Messages;

public final class ServerEventListener implements Listener {

    private final Players players;
    private final SettingsStore settings;
    private final Messages messages;
    private final Supplier<EventBook> book;
    private final ApiEvents api;
    private final Set<UUID> kicked = ConcurrentHashMap.newKeySet();

    public ServerEventListener(
            Players players, SettingsStore settings, Messages messages, Supplier<EventBook> book, ApiEvents api) {
        this.api = Objects.requireNonNull(api, "api");
        this.players = Objects.requireNonNull(players, "players");
        this.settings = Objects.requireNonNull(settings, "settings");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.book = Objects.requireNonNull(book, "book");
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        Chatter chatter = players.of(player);
        event.joinMessage(null);
        if (chatter.vanished() || (player.hasPlayedBefore() && book.get().network())) {
            return;
        }
        EventLines lines =
                player.hasPlayedBefore() ? book.get().join() : book.get().firstJoin();
        String kind = player.hasPlayedBefore() ? "JOIN" : "FIRST_JOIN";
        lines.pick(chatter.groups(), Optional.empty())
                .ifPresent(line -> tell(kind, chatter, Toggle.JOIN_QUIT, line, person(chatter)));
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onQuit(PlayerQuitEvent event) {
        Chatter chatter = players.of(event.getPlayer());
        event.quitMessage(null);
        if (kicked.remove(chatter.id()) || chatter.vanished() || book.get().network()) {
            return;
        }
        book.get()
                .quit()
                .pick(chatter.groups(), Optional.empty())
                .ifPresent(line -> tell("QUIT", chatter, Toggle.JOIN_QUIT, line, person(chatter)));
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDeath(PlayerDeathEvent event) {
        Player player = event.getPlayer();
        Chatter chatter = players.of(player);
        Component vanilla = Optional.ofNullable(event.deathMessage()).orElse(Component.empty());
        event.deathMessage(null);
        if (chatter.vanished()) {
            return;
        }
        EntityDamageEvent last = player.getLastDamageCause();
        Optional<String> cause =
                Optional.ofNullable(last).map(damage -> damage.getCause().name().toLowerCase(Locale.ROOT));
        Player killer = player.getKiller();
        Component weapon = Component.empty();
        String killerName = "";
        if (killer != null) {
            killerName = killer.getName();
            ItemStack hand = killer.getInventory().getItemInMainHand();
            if (!hand.getType().isAir()) {
                weapon = hand.displayName();
            }
            if (cause.isEmpty() || cause.get().equals("entity_attack")) {
                cause = Optional.of("player");
            }
        }
        String by = killerName;
        Component with = weapon;
        book.get()
                .death()
                .pick(chatter.groups(), cause)
                .ifPresent(line -> tell(
                        "DEATH",
                        chatter,
                        Toggle.DEATHS,
                        line,
                        person(chatter),
                        Text.placeholder("killer", by),
                        Text.component("weapon", with),
                        Text.component("vanilla", vanilla)));
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onKick(PlayerKickEvent event) {
        Chatter chatter = players.of(event.getPlayer());
        Optional<String> line = book.get().kick().pick(chatter.groups(), Optional.empty());
        event.leaveMessage(Component.empty());
        kicked.add(chatter.id());
        if (chatter.vanished() || line.isEmpty()) {
            return;
        }
        tell("KICK", chatter, Toggle.JOIN_QUIT, line.get(), person(chatter), Text.component("reason", event.reason()));
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onAdvancement(PlayerAdvancementDoneEvent event) {
        if (event.message() == null) {
            return;
        }
        Chatter chatter = players.of(event.getPlayer());
        Optional<String> line = book.get().advancement().pick(chatter.groups(), Optional.empty());
        event.message(null);
        if (chatter.vanished() || line.isEmpty()) {
            return;
        }
        var display = event.getAdvancement().getDisplay();
        Component title = display == null ? Component.empty() : display.title();
        tell(
                "ADVANCEMENT",
                chatter,
                Toggle.JOIN_QUIT,
                line.get(),
                person(chatter),
                Text.component("advancement", title));
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onUnknownCommand(UnknownCommandEvent event) {
        EventBook current = book.get();
        if (!current.rewriteUnknown()) {
            return;
        }
        CommandSender sender = event.getSender();
        Optional<String> line = current.unknownCommand().pick(java.util.List.of(), Optional.empty());
        if (line.isEmpty()) {
            return;
        }
        String typed = event.getCommandLine();
        int space = typed.indexOf(' ');
        String label = space < 0 ? typed : typed.substring(0, space);
        if (sender.getServer().getCommandMap().getCommand(label) != null) {
            return;
        }
        event.message(messages.renderLine(sender, line.get(), Text.placeholder("command", label)));
    }

    private static TagResolver[] person(Chatter chatter) {
        return new TagResolver[] {
            Text.placeholder("player", chatter.name()), Text.parsed("display", chatter.displayName())
        };
    }

    private void tell(String kind, Chatter who, Toggle toggle, String line, TagResolver[] person, TagResolver... more) {
        TagResolver[] all = new TagResolver[person.length + more.length];
        System.arraycopy(person, 0, all, 0, person.length);
        System.arraycopy(more, 0, all, person.length, more.length);
        for (Chatter reader : players.all()) {
            if (settings.settingsOf(reader.id()).isOn(toggle)) {
                reader.audience().sendMessage(messages.renderLine(reader.audience(), line, all));
            }
        }
        CommandSender console = Bukkit.getConsoleSender();
        Component drawn = messages.renderLine(console, line, all);
        console.sendMessage(drawn);
        api.serverLine(kind, who.id(), who.name(), drawn);
    }
}
