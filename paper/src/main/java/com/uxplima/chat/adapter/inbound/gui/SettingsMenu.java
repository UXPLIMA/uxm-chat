package com.uxplima.chat.adapter.inbound.gui;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.bukkit.entity.Player;

import net.kyori.adventure.text.Component;

import com.uxplima.chat.application.Permissions;
import com.uxplima.chat.application.message.MenuKeys;
import com.uxplima.chat.application.port.SettingsStore;
import com.uxplima.chat.domain.settings.MentionStyle;
import com.uxplima.chat.domain.settings.PlayerSettings;
import com.uxplima.chat.domain.settings.Toggle;
import com.uxplima.uxmlib.gui.style.Lore;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.runtime.MenuActionContext;
import com.uxplima.uxmlib.menu.runtime.MenuContext;
import com.uxplima.uxmlib.text.message.Messages;
import com.uxplima.uxmlib.text.style.Styler;

public final class SettingsMenu {

    public static final String MENU = "settings";

    private static final String SOURCE = "chat:settings";
    private static final String ACTION_FLIP = "chat:setting-flip";
    private static final String PLACEHOLDER_ICON = "setting_icon";
    private static final String PLACEHOLDER_TILE = "tile_setting";
    private static final String PLACEHOLDER_ON = "setting_on";

    public record Row(Optional<Toggle> toggle) {}

    private record Face(MenuKeys title, MenuKeys text, String icon) {}

    private static Face face(Toggle toggle) {
        return switch (toggle) {
            case PUBLIC_CHAT -> new Face(MenuKeys.SETTING_PUBLIC_CHAT, MenuKeys.SETTING_PUBLIC_CHAT_TEXT, "OAK_SIGN");
            case PRIVATE_MESSAGES ->
                new Face(MenuKeys.SETTING_PRIVATE_MESSAGES, MenuKeys.SETTING_PRIVATE_MESSAGES_TEXT, "WRITABLE_BOOK");
            case STRANGER_MESSAGES ->
                new Face(MenuKeys.SETTING_STRANGER_MESSAGES, MenuKeys.SETTING_STRANGER_MESSAGES_TEXT, "IRON_DOOR");
            case MENTIONS -> new Face(MenuKeys.SETTING_MENTIONS, MenuKeys.SETTING_MENTIONS_TEXT, "BELL");
            case SOUNDS -> new Face(MenuKeys.SETTING_SOUNDS, MenuKeys.SETTING_SOUNDS_TEXT, "NOTE_BLOCK");
            case JOIN_QUIT -> new Face(MenuKeys.SETTING_JOIN_QUIT, MenuKeys.SETTING_JOIN_QUIT_TEXT, "OAK_DOOR");
            case DEATHS -> new Face(MenuKeys.SETTING_DEATHS, MenuKeys.SETTING_DEATHS_TEXT, "SKELETON_SKULL");
            case ANNOUNCEMENTS ->
                new Face(MenuKeys.SETTING_ANNOUNCEMENTS, MenuKeys.SETTING_ANNOUNCEMENTS_TEXT, "GOAT_HORN");
            case BUBBLES -> new Face(MenuKeys.SETTING_BUBBLES, MenuKeys.SETTING_BUBBLES_TEXT, "PAPER");
            case SPY -> new Face(MenuKeys.SETTING_SPY, MenuKeys.SETTING_SPY_TEXT, "SPYGLASS");
        };
    }

    private final Windows windows;
    private final Messages messages;
    private final Styler styler;
    private final SettingsStore settings;

    public SettingsMenu(
            MenuBindings bindings, Windows windows, Messages messages, Styler styler, SettingsStore settings) {
        this.windows = Objects.requireNonNull(windows, "windows");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.styler = Objects.requireNonNull(styler, "styler");
        this.settings = Objects.requireNonNull(settings, "settings");
        Objects.requireNonNull(bindings, "bindings");
        bindings.list(SOURCE, this::rows);
        bindings.action(ACTION_FLIP, this::flip);
        bindings.placeholder(PLACEHOLDER_ICON, context -> icon(row(context)));
        bindings.placeholder(PLACEHOLDER_TILE, this::tile);
        bindings.placeholder(PLACEHOLDER_ON, context -> String.valueOf(on(context.viewer(), row(context))));
    }

    public void open(Player player) {
        windows.open(Objects.requireNonNull(player, "player"), MENU, null);
    }

    private List<Row> rows(MenuContext context) {
        Player viewer = context.viewer();
        boolean spies = viewer.getEffectivePermissions().stream()
                .anyMatch(
                        granted -> granted.getValue() && granted.getPermission().startsWith(Permissions.SPY_FAMILY));
        List<Row> rows = new ArrayList<>();
        for (Toggle toggle : Toggle.values()) {
            if (toggle != Toggle.SPY || spies) {
                rows.add(new Row(Optional.of(toggle)));
            }
        }
        rows.add(new Row(Optional.empty()));
        return rows;
    }

    private void flip(MenuActionContext context) {
        Player player = context.player();
        Row row = row(context.context());
        PlayerSettings current = settings.settingsOf(player.getUniqueId());
        PlayerSettings next =
                row.toggle().map(current::flip).orElseGet(() -> current.withMentionStyle(nextStyle(current)));
        settings.saveSettings(player.getUniqueId(), next);
        open(player);
    }

    private static MentionStyle nextStyle(PlayerSettings current) {
        List<MentionStyle> all = Arrays.asList(MentionStyle.values());
        return all.get((all.indexOf(current.mentionStyle()) + 1) % all.size());
    }

    private boolean on(Player viewer, Row row) {
        PlayerSettings current = settings.settingsOf(viewer.getUniqueId());
        return row.toggle().map(current::isOn).orElse(current.mentionStyle() != MentionStyle.NONE);
    }

    private static String icon(Row row) {
        return row.toggle().map(toggle -> face(toggle).icon()).orElse("LIGHTNING_ROD");
    }

    private String tile(MenuContext context) {
        Player viewer = context.viewer();
        Row row = row(context);
        PlayerSettings current = settings.settingsOf(viewer.getUniqueId());
        MenuKeys title = row.toggle().map(toggle -> face(toggle).title()).orElse(MenuKeys.SETTING_MENTION_STYLE);
        MenuKeys text = row.toggle().map(toggle -> face(toggle).text()).orElse(MenuKeys.SETTING_MENTION_STYLE_TEXT);
        Component state = row.toggle()
                .map(toggle -> messages.render(viewer, current.isOn(toggle) ? MenuKeys.STATE_ON : MenuKeys.STATE_OFF))
                .orElseGet(() -> messages.render(viewer, styleKey(current.mentionStyle())));
        Component lore = Lore.of(styler.theme())
                .crumb(messages.render(viewer, MenuKeys.SETTINGS_CRUMB))
                .description(messages.render(viewer, MenuKeys.LORE_DESCRIPTION), messages.render(viewer, text))
                .details(messages.render(viewer, MenuKeys.LORE_DETAILS))
                .status(messages.render(viewer, MenuKeys.STATE_LABEL), state)
                .action(messages.render(
                        viewer, row.toggle().isPresent() ? MenuKeys.ACTION_FLIP : MenuKeys.ACTION_CYCLE))
                .build();
        return TileTitles.serialize(TileTitles.titled(styler.theme(), context, messages.render(viewer, title), lore));
    }

    private static MenuKeys styleKey(MentionStyle style) {
        return switch (style) {
            case SOUND -> MenuKeys.STYLE_SOUND;
            case ACTION_BAR -> MenuKeys.STYLE_ACTIONBAR;
            case TITLE -> MenuKeys.STYLE_TITLE;
            case BOSS_BAR -> MenuKeys.STYLE_BOSSBAR;
            case NONE -> MenuKeys.STYLE_NONE;
        };
    }

    private static Row row(MenuContext context) {
        return context.entry(Row.class);
    }
}
