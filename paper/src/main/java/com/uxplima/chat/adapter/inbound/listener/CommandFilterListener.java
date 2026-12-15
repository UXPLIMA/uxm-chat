package com.uxplima.chat.adapter.inbound.listener;

import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.function.Supplier;

import org.bukkit.command.Command;
import org.bukkit.command.PluginIdentifiableCommand;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;

import com.uxplima.chat.adapter.outbound.paper.Players;
import com.uxplima.chat.application.chat.ChatService;
import com.uxplima.uxmlib.text.message.Messages;

public final class CommandFilterListener implements Listener {

    private final Players players;
    private final ChatService chat;
    private final Messages messages;
    private final Supplier<Set<String>> commands;
    private final Set<String> screensItself;

    public CommandFilterListener(
            Players players,
            ChatService chat,
            Messages messages,
            Supplier<Set<String>> commands,
            Set<String> screensItself) {
        this.players = Objects.requireNonNull(players, "players");
        this.chat = Objects.requireNonNull(chat, "chat");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.commands = Objects.requireNonNull(commands, "commands");
        this.screensItself = Set.copyOf(screensItself);
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onCommand(PlayerCommandPreprocessEvent event) {
        String line = event.getMessage();
        int space = line.indexOf(' ');
        if (space < 0) {
            return;
        }
        String label = line.substring(1, space).toLowerCase(Locale.ROOT);
        int colon = label.indexOf(':');
        String bare = colon < 0 ? label : label.substring(colon + 1);
        if (!commands.get().contains(bare) || (screensItself.contains(bare) && ours(event, label))) {
            return;
        }
        String words = line.substring(space + 1);
        ChatService.Screened screened = chat.screen(players.of(event.getPlayer()), words, "/" + bare);
        if (screened.refusal().isPresent()) {
            event.setCancelled(true);
            messages.send(
                    event.getPlayer(),
                    screened.refusal().get().key(),
                    screened.refusal().get().valuesFor(messages, event.getPlayer()));
            return;
        }
        if (!screened.text().equals(words)) {
            event.setMessage(line.substring(0, space + 1) + screened.text());
        }
    }

    private static boolean ours(PlayerCommandPreprocessEvent event, String label) {
        Command command = event.getPlayer().getServer().getCommandMap().getCommand(label);
        return command instanceof PluginIdentifiableCommand owned
                && owned.getPlugin().getName().equals("uxmChat");
    }
}
