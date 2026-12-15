package com.uxplima.chat.adapter.inbound.listener;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.SignChangeEvent;
import org.bukkit.event.inventory.PrepareAnvilEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerEditBookEvent;
import org.bukkit.inventory.meta.BookMeta;

import net.kyori.adventure.text.Component;

import com.uxplima.chat.adapter.outbound.paper.Players;
import com.uxplima.chat.application.Permissions;
import com.uxplima.chat.application.Reply;
import com.uxplima.chat.application.chat.ChatService;
import com.uxplima.chat.application.message.StaffKeys;
import com.uxplima.chat.application.port.Chatter;
import com.uxplima.chat.application.port.SettingsStore;
import com.uxplima.chat.domain.settings.Toggle;
import com.uxplima.uxmlib.text.Text;
import com.uxplima.uxmlib.text.message.MessageKey;
import com.uxplima.uxmlib.text.message.Messages;

public final class SpyListener implements Listener {

    public static final String COMMANDS = Permissions.SPY_COMMAND;
    public static final String SURFACES = Permissions.SPY_SURFACE;

    private final Players players;
    private final SettingsStore settings;
    private final Messages messages;
    private final ChatService chat;
    private final Supplier<Set<String>> secret;
    private final BooleanSupplier filterSurfaces;

    @SuppressWarnings("TooManyParameters")
    public SpyListener(
            Players players,
            SettingsStore settings,
            Messages messages,
            ChatService chat,
            Supplier<Set<String>> secret,
            BooleanSupplier filterSurfaces) {
        this.players = Objects.requireNonNull(players, "players");
        this.settings = Objects.requireNonNull(settings, "settings");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.chat = Objects.requireNonNull(chat, "chat");
        this.secret = Objects.requireNonNull(secret, "secret");
        this.filterSurfaces = Objects.requireNonNull(filterSurfaces, "filterSurfaces");
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onCommand(PlayerCommandPreprocessEvent event) {
        String line = event.getMessage();
        int space = line.indexOf(' ');
        String label = (space < 0 ? line.substring(1) : line.substring(1, space)).toLowerCase(Locale.ROOT);
        String bare = label.contains(":") ? label.substring(label.indexOf(':') + 1) : label;
        String shown = secret.get().contains(bare) && space >= 0 ? line.substring(0, space) + " ***" : line;
        tell(event.getPlayer(), COMMANDS, StaffKeys.SPY_COMMAND, "command", shown);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onSign(SignChangeEvent event) {
        String text = String.join(" ", event.lines().stream().map(Text::plain).toList())
                .strip();
        if (text.isEmpty()) {
            return;
        }
        if (blocked(event.getPlayer(), text, "sign")) {
            event.setCancelled(true);
            return;
        }
        tell(event.getPlayer(), SURFACES, StaffKeys.SPY_SIGN, "text", text);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBook(PlayerEditBookEvent event) {
        BookMeta book = event.getNewBookMeta();
        StringBuilder text = new StringBuilder();
        if (book.hasTitle() && book.title() != null) {
            text.append(Text.plain(Objects.requireNonNull(book.title()))).append(": ");
        }
        List<Component> pages = book.pages();
        pages.forEach(page -> text.append(Text.plain(page)).append(' '));
        String written = text.toString().strip();
        if (written.isEmpty()) {
            return;
        }
        if (blocked(event.getPlayer(), written, "book")) {
            event.setCancelled(true);
            return;
        }
        tell(
                event.getPlayer(),
                SURFACES,
                StaffKeys.SPY_BOOK,
                "text",
                written.length() > 200 ? written.substring(0, 200) + "..." : written);
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onAnvil(PrepareAnvilEvent event) {
        String name = event.getView().getRenameText();
        if (name == null || name.isBlank() || !(event.getView().getPlayer() instanceof Player player)) {
            return;
        }
        if (filterSurfaces.getAsBoolean()
                && chat.look(players.of(player), name, "anvil").isPresent()) {
            event.setResult(null);
        }
    }

    private boolean blocked(Player player, String text, String where) {
        if (!filterSurfaces.getAsBoolean()) {
            return false;
        }
        Optional<Reply> refusal = chat.look(players.of(player), text, where);
        refusal.ifPresent(reply -> messages.send(player, reply.key(), reply.valuesFor(messages, player)));
        return refusal.isPresent();
    }

    private void tell(Player author, String permission, MessageKey key, String name, String value) {
        for (Chatter spy : players.all()) {
            if (spy.id().equals(author.getUniqueId()) || !spy.hasPermission(permission)) {
                continue;
            }
            if (!settings.settingsOf(spy.id()).isOn(Toggle.SPY)) {
                continue;
            }
            messages.send(
                    spy.audience(), key, Text.placeholder("player", author.getName()), Text.placeholder(name, value));
        }
    }
}
