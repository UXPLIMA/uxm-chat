package com.uxplima.chat.adapter.inbound.gui;

import net.kyori.adventure.text.Component;

import com.uxplima.uxmlib.gui.style.Tiles;
import com.uxplima.uxmlib.menu.runtime.MenuContext;
import com.uxplima.uxmlib.text.Text;
import com.uxplima.uxmlib.text.style.Theme;

final class TileTitles {

    private static final String OPEN = "";

    private static final String CLOSE = "";

    private TileTitles() {}

    static Component titled(Theme theme, MenuContext context, Component title, Component lore) {
        int slot = context.slot();
        return slot < 0 ? Tiles.titled(theme, title, lore) : Tiles.titled(theme, title, lore, slot);
    }

    static Component verbatim(String words) {
        return Component.text(OPEN + words + CLOSE);
    }

    static Component verbatim(Component words) {
        return Component.text(OPEN).append(words).append(Component.text(CLOSE));
    }

    static String serialize(Component tile) {
        return Text.serialize(tile).replace(OPEN, "<plain>").replace(CLOSE, "</plain>");
    }
}
