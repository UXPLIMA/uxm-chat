package com.uxplima.chat.adapter.inbound.command;

import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.function.BiConsumer;
import java.util.function.Supplier;

import org.bukkit.entity.Player;

import com.uxplima.chat.adapter.outbound.paper.Players;
import com.uxplima.chat.application.Permissions;
import com.uxplima.chat.application.message.StaffKeys;
import com.uxplima.chat.application.port.Chatter;
import com.uxplima.uxmlib.command.Sender;
import com.uxplima.uxmlib.command.annotation.SuggestUsing;
import com.uxplima.uxmlib.command.annotation.annotations.Arg;
import com.uxplima.uxmlib.command.annotation.annotations.FromConfig;
import com.uxplima.uxmlib.command.annotation.annotations.Permission;
import com.uxplima.uxmlib.command.annotation.annotations.PlayerOnly;
import com.uxplima.uxmlib.command.annotation.annotations.Subcommand;
import com.uxplima.uxmlib.text.Text;

@FromConfig(value = MacroCommand.KEY, fallbackName = "macro", description = "Send a saved staff message")
public final class MacroCommand {

    public static final String KEY = "macro";
    public static final String MACROS = "uxmchat:macros";

    private final Supplier<Map<String, String>> macros;
    private final Players players;
    private final Replies replies;
    private final BiConsumer<Chatter, String> say;

    public MacroCommand(
            Supplier<Map<String, String>> macros, Players players, Replies replies, BiConsumer<Chatter, String> say) {
        this.macros = Objects.requireNonNull(macros, "macros");
        this.players = Objects.requireNonNull(players, "players");
        this.replies = Objects.requireNonNull(replies, "replies");
        this.say = Objects.requireNonNull(say, "say");
    }

    @Subcommand("")
    @Permission(Permissions.MACRO)
    @PlayerOnly
    public void say(Sender sender, @Arg("macro") @SuggestUsing(MACROS) String name) {
        Player me = sender.player().orElseThrow();
        String line = macros.get().get(name.toLowerCase(Locale.ROOT));
        if (line == null) {
            replies.messages().send(me, StaffKeys.MACRO_UNKNOWN, Text.placeholder("input", name));
            return;
        }
        say.accept(players.of(me), line);
    }
}
