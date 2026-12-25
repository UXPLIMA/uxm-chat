package com.uxplima.chat.adapter.inbound.command;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.Consumer;

import org.bukkit.entity.Player;

import com.uxplima.chat.adapter.outbound.paper.Players;
import com.uxplima.chat.application.Permissions;
import com.uxplima.chat.application.chat.LineRenderer;
import com.uxplima.chat.application.cosmetic.Colours;
import com.uxplima.chat.application.message.CosmeticKeys;
import com.uxplima.chat.application.port.Chatter;
import com.uxplima.chat.application.text.LetterColours;
import com.uxplima.chat.domain.colour.ColourPreset;
import com.uxplima.chat.domain.colour.Modifier;
import com.uxplima.uxmlib.command.Sender;
import com.uxplima.uxmlib.command.annotation.SuggestUsing;
import com.uxplima.uxmlib.command.annotation.annotations.Arg;
import com.uxplima.uxmlib.command.annotation.annotations.FromConfig;
import com.uxplima.uxmlib.command.annotation.annotations.Permission;
import com.uxplima.uxmlib.command.annotation.annotations.PlayerOnly;
import com.uxplima.uxmlib.command.annotation.annotations.Subcommand;
import com.uxplima.uxmlib.text.Text;

@FromConfig(value = ColourCommand.KEY, fallbackName = "chatcolor", description = "Choose the colour of your chat")
public final class ColourCommand {

    public static final String KEY = "chatcolor";
    public static final String COLOURS = "uxmchat:colours";
    public static final String STYLES = "uxmchat:styles";

    private final Colours colours;
    private final Players players;
    private final Replies replies;
    private final Consumer<Player> menu;

    public ColourCommand(Colours colours, Players players, Replies replies, Consumer<Player> menu) {
        this.colours = Objects.requireNonNull(colours, "colours");
        this.players = Objects.requireNonNull(players, "players");
        this.replies = Objects.requireNonNull(replies, "replies");
        this.menu = Objects.requireNonNull(menu, "menu");
    }

    @Subcommand("")
    @Permission(Permissions.COLOUR)
    @PlayerOnly
    public void root(Sender sender) {
        menu.accept(sender.player().orElseThrow());
    }

    @FromConfig(value = "set", fallbackName = "set", description = "Pick a chat colour")
    @Permission(Permissions.COLOUR)
    @PlayerOnly
    public void set(Sender sender, @Arg("colour") @SuggestUsing(COLOURS) String colour) {
        Player me = sender.player().orElseThrow();
        replies.send(me, colours.choose(players.of(me), colour));
    }

    @FromConfig(value = "style", fallbackName = "style", description = "Turn a text style on or off")
    @Permission(Permissions.COLOUR)
    @PlayerOnly
    public void style(Sender sender, @Arg("style") @SuggestUsing(STYLES) String style) {
        Player me = sender.player().orElseThrow();
        Modifier modifier;
        try {
            modifier = Modifier.valueOf(style.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException unknown) {
            replies.messages().send(me, CosmeticKeys.COLOUR_UNKNOWN, Text.placeholder("input", style));
            return;
        }
        replies.send(me, colours.flip(players.of(me), modifier));
    }

    @FromConfig(value = "clear", fallbackName = "clear", description = "Remove your chat colour and styles")
    @Permission(Permissions.COLOUR)
    @PlayerOnly
    public void clear(Sender sender) {
        Player me = sender.player().orElseThrow();
        replies.send(me, colours.clear(players.of(me)));
    }

    @FromConfig(value = "list", fallbackName = "list", description = "List the colours you can pick")
    @Permission(Permissions.COLOUR)
    @PlayerOnly
    public void list(Sender sender) {
        Player me = sender.player().orElseThrow();
        Chatter chatter = players.of(me);
        replies.messages().send(me, CosmeticKeys.COLOUR_LIST_HEADER);
        for (ColourPreset preset : colours.available(chatter)) {
            replies.messages()
                    .send(
                            me,
                            CosmeticKeys.COLOUR_LIST_ENTRY,
                            Text.placeholder("id", preset.id()),
                            Text.component(
                                    "sample",
                                    LineRenderer.draw(
                                            Colours.sample(
                                                    preset, replies.messages().expandLine(me, preset.display())),
                                            List.of(LetterColours.resolver()),
                                            LineRenderer.JAVA)));
        }
    }
}
