package com.uxplima.chat.adapter.inbound.gui;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Supplier;

import org.bukkit.entity.Player;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.minimessage.tag.Tag;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

import com.uxplima.chat.adapter.outbound.paper.Players;
import com.uxplima.chat.application.chat.Emojis;
import com.uxplima.chat.application.message.MenuKeys;
import com.uxplima.uxmlib.gui.style.Lore;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.runtime.MenuActionContext;
import com.uxplima.uxmlib.menu.runtime.MenuContext;
import com.uxplima.uxmlib.text.Text;
import com.uxplima.uxmlib.text.message.Messages;
import com.uxplima.uxmlib.text.style.Styler;

public final class EmojiMenu {

    public static final String MENU = "emojis";

    public record Row(String shortcut, Emojis.Emoji emoji) {}

    private final Windows windows;
    private final Messages messages;
    private final Styler styler;
    private final Supplier<Emojis> emojis;
    private final Players players;

    public EmojiMenu(
            MenuBindings bindings,
            Windows windows,
            Messages messages,
            Styler styler,
            Supplier<Emojis> emojis,
            Players players) {
        this.windows = Objects.requireNonNull(windows, "windows");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.styler = Objects.requireNonNull(styler, "styler");
        this.emojis = Objects.requireNonNull(emojis, "emojis");
        this.players = Objects.requireNonNull(players, "players");
        Objects.requireNonNull(bindings, "bindings");
        bindings.list("chat:emojis", this::rows);
        bindings.condition("chat:emojis-none", (context, args) -> rows(context).isEmpty());
        bindings.action("chat:emoji-copy", this::copy);
        bindings.placeholder("tile_emoji", this::tile);
    }

    public void open(Player player) {
        windows.open(Objects.requireNonNull(player, "player"), MENU, null);
    }

    private List<Row> rows(MenuContext context) {
        Map<String, Row> once = new LinkedHashMap<>();
        for (Map.Entry<String, Emojis.Emoji> entry : emojis.get().usableBy(players.of(context.viewer()))) {
            once.putIfAbsent(entry.getValue().name(), new Row(entry.getKey(), entry.getValue()));
        }
        return List.copyOf(once.values());
    }

    private void copy(MenuActionContext context) {
        Player player = context.player();
        Row row = context.context().entry(Row.class);
        player.closeInventory();
        messages.send(
                player,
                MenuKeys.EMOJI_COPY,
                TagResolver.resolver("copy", Tag.styling(ClickEvent.copyToClipboard(row.shortcut()))),
                Text.parsed("glyph", row.emoji().glyph()),
                Text.placeholder("shortcut", row.shortcut()));
    }

    private String tile(MenuContext context) {
        Player viewer = context.viewer();
        Row row = context.entry(Row.class);
        Component lore = Lore.of(styler.theme())
                .crumb(messages.render(viewer, MenuKeys.EMOJI_CRUMB))
                .details(messages.render(viewer, MenuKeys.LORE_DETAILS))
                .row(messages.render(viewer, MenuKeys.EMOJI_SHORTCUT), TileTitles.verbatim(row.shortcut()))
                .action(messages.render(viewer, MenuKeys.EMOJI_ACTION))
                .build();
        return TileTitles.serialize(TileTitles.titled(
                styler.theme(),
                context,
                Text.mini(row.emoji().glyph())
                        .append(Component.text(" " + row.emoji().name())),
                lore));
    }
}
