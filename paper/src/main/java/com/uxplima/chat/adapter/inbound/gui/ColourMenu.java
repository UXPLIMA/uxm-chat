package com.uxplima.chat.adapter.inbound.gui;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;

import org.bukkit.entity.Player;

import net.kyori.adventure.text.Component;

import com.uxplima.chat.adapter.inbound.command.Replies;
import com.uxplima.chat.adapter.outbound.paper.Players;
import com.uxplima.chat.application.chat.LineRenderer;
import com.uxplima.chat.application.cosmetic.Colours;
import com.uxplima.chat.application.message.MenuKeys;
import com.uxplima.chat.application.port.Chatter;
import com.uxplima.chat.application.text.Escapes;
import com.uxplima.chat.application.text.LetterColours;
import com.uxplima.chat.domain.colour.ColourChoice;
import com.uxplima.chat.domain.colour.ColourPreset;
import com.uxplima.chat.domain.colour.Modifier;
import com.uxplima.uxmlib.gui.style.Lore;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.runtime.MenuActionContext;
import com.uxplima.uxmlib.menu.runtime.MenuContext;
import com.uxplima.uxmlib.text.Text;
import com.uxplima.uxmlib.text.message.Messages;
import com.uxplima.uxmlib.text.style.Styler;

public final class ColourMenu {

    public static final String MENU = "colours";

    public record PresetRow(ColourPreset preset) {}

    public record StyleRow(Modifier modifier) {}

    private final Windows windows;
    private final Messages messages;
    private final Styler styler;
    private final Colours colours;
    private final Players players;
    private final Replies replies;

    public ColourMenu(
            MenuBindings bindings,
            Windows windows,
            Messages messages,
            Styler styler,
            Colours colours,
            Players players,
            Replies replies) {
        this.windows = Objects.requireNonNull(windows, "windows");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.styler = Objects.requireNonNull(styler, "styler");
        this.colours = Objects.requireNonNull(colours, "colours");
        this.players = Objects.requireNonNull(players, "players");
        this.replies = Objects.requireNonNull(replies, "replies");
        Objects.requireNonNull(bindings, "bindings");
        bindings.list(
                "chat:colour-presets",
                context -> colours.all().stream().map(PresetRow::new).toList());
        bindings.list(
                "chat:colour-styles",
                context -> Arrays.stream(Modifier.values()).map(StyleRow::new).toList());
        bindings.action("chat:colour-pick", this::pick);
        bindings.action("chat:colour-style", this::style);
        bindings.action("chat:colour-clear", this::clear);
        bindings.placeholder(
                "colour_icon",
                context -> context.entry(PresetRow.class).preset().icon());
        bindings.placeholder("colour_worn", this::worn);
        bindings.placeholder("tile_colour", this::presetTile);
        bindings.placeholder("style_on", this::styleOn);
        bindings.placeholder("tile_style", this::styleTile);
        bindings.placeholder("tile_colour_clear", this::clearTile);
    }

    public void open(Player player) {
        windows.open(Objects.requireNonNull(player, "player"), MENU, null);
    }

    private void pick(MenuActionContext context) {
        Player player = context.player();
        replies.send(
                player,
                colours.choose(
                        players.of(player),
                        context.context().entry(PresetRow.class).preset().id()));
        open(player);
    }

    private void style(MenuActionContext context) {
        Player player = context.player();
        replies.send(
                player,
                colours.flip(
                        players.of(player),
                        context.context().entry(StyleRow.class).modifier()));
        open(player);
    }

    private void clear(MenuActionContext context) {
        Player player = context.player();
        player.closeInventory();
        replies.send(player, colours.clear(players.of(player)));
    }

    private String worn(MenuContext context) {
        ColourChoice choice = colours.choiceOf(players.of(context.viewer()));
        return String.valueOf(choice.preset()
                .filter(context.entry(PresetRow.class).preset().id()::equals)
                .isPresent());
    }

    private String styleOn(MenuContext context) {
        ColourChoice choice = colours.choiceOf(players.of(context.viewer()));
        return String.valueOf(
                choice.modifiers().contains(context.entry(StyleRow.class).modifier()));
    }

    private String presetTile(MenuContext context) {
        Player viewer = context.viewer();
        Chatter chatter = players.of(viewer);
        ColourPreset preset = context.entry(PresetRow.class).preset();
        boolean may = Colours.may(chatter, preset);
        boolean worn =
                colours.choiceOf(chatter).preset().filter(preset.id()::equals).isPresent();
        MenuKeys state =
                worn ? MenuKeys.COLOUR_STATE_WORN : may ? MenuKeys.COLOUR_STATE_FREE : MenuKeys.COLOUR_STATE_LOCKED;
        Component preview = LineRenderer.draw(
                Colours.sample(preset, Escapes.escape(viewer.getName())),
                List.of(LetterColours.resolver()),
                LineRenderer.JAVA);
        Component lore = Lore.of(styler.theme())
                .crumb(messages.render(viewer, MenuKeys.COLOUR_CRUMB))
                .description(
                        messages.render(viewer, MenuKeys.LORE_DESCRIPTION),
                        messages.render(viewer, MenuKeys.COLOUR_TEXT))
                .details(messages.render(viewer, MenuKeys.LORE_DETAILS))
                .row(messages.render(viewer, MenuKeys.COLOUR_PREVIEW), TileTitles.verbatim(preview))
                .status(messages.render(viewer, MenuKeys.STATE_LABEL), messages.render(viewer, state))
                .action(messages.render(viewer, may ? MenuKeys.COLOUR_ACTION_PICK : MenuKeys.COLOUR_ACTION_LOCKED))
                .build();
        Component title = LineRenderer.draw(
                Colours.sample(preset, messages.expandLine(viewer, preset.display())),
                List.of(LetterColours.resolver()),
                LineRenderer.JAVA);
        return TileTitles.serialize(TileTitles.titled(styler.theme(), context, TileTitles.verbatim(title), lore));
    }

    private String styleTile(MenuContext context) {
        Player viewer = context.viewer();
        Chatter chatter = players.of(viewer);
        Modifier modifier = context.entry(StyleRow.class).modifier();
        boolean on = colours.choiceOf(chatter).modifiers().contains(modifier);
        boolean may = Colours.mayStyle(chatter, modifier);
        Component lore = Lore.of(styler.theme())
                .crumb(messages.render(viewer, MenuKeys.STYLE_CRUMB))
                .description(
                        messages.render(viewer, MenuKeys.LORE_DESCRIPTION),
                        messages.render(viewer, MenuKeys.STYLE_TEXT))
                .details(messages.render(viewer, MenuKeys.LORE_DETAILS))
                .row(
                        messages.render(viewer, MenuKeys.COLOUR_PREVIEW),
                        TileTitles.verbatim(Text.mini("<" + modifier.tag() + ">" + Escapes.escape(viewer.getName()))))
                .status(
                        messages.render(viewer, MenuKeys.STATE_LABEL),
                        messages.render(viewer, on ? MenuKeys.STATE_ON : MenuKeys.STATE_OFF))
                .action(messages.render(viewer, may ? MenuKeys.ACTION_FLIP : MenuKeys.COLOUR_ACTION_LOCKED))
                .build();
        Component title = messages.render(viewer, styleName(modifier));
        return TileTitles.serialize(TileTitles.titled(styler.theme(), context, title, lore));
    }

    private static MenuKeys styleName(Modifier modifier) {
        return switch (modifier) {
            case BOLD -> MenuKeys.STYLE_BOLD;
            case ITALIC -> MenuKeys.STYLE_ITALIC;
            case UNDERLINED -> MenuKeys.STYLE_UNDERLINED;
            case STRIKETHROUGH -> MenuKeys.STYLE_STRIKETHROUGH;
            case OBFUSCATED -> MenuKeys.STYLE_OBFUSCATED;
        };
    }

    private String clearTile(MenuContext context) {
        Player viewer = context.viewer();
        Component lore = Lore.of(styler.theme())
                .crumb(messages.render(viewer, MenuKeys.COLOUR_CRUMB))
                .description(
                        messages.render(viewer, MenuKeys.LORE_DESCRIPTION),
                        messages.render(viewer, MenuKeys.COLOUR_CLEAR_TEXT))
                .action(messages.render(viewer, MenuKeys.ACTION_CLEAR))
                .build();
        return TileTitles.serialize(
                TileTitles.titled(styler.theme(), context, messages.render(viewer, MenuKeys.COLOUR_CLEAR), lore));
    }
}
