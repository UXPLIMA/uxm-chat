package com.uxplima.chat.adapter.inbound.command;

import java.util.Objects;

import org.bukkit.entity.Player;

import com.uxplima.chat.adapter.inbound.gui.ChatEditors;
import com.uxplima.chat.application.Permissions;
import com.uxplima.uxmlib.command.Sender;
import com.uxplima.uxmlib.command.annotation.annotations.FromConfig;
import com.uxplima.uxmlib.command.annotation.annotations.Permission;
import com.uxplima.uxmlib.command.annotation.annotations.PlayerOnly;

@FromConfig(
        value = EditorCommand.KEY,
        fallbackName = "chateditor",
        description = "Edit channels, tags and announcements")
public final class EditorCommand {

    public static final String KEY = "chateditor";

    private final ChatEditors editors;
    private final ChatEditors.Kind channels;
    private final ChatEditors.Kind tags;
    private final ChatEditors.Kind bundles;
    private final ChatEditors.Kind announcements;

    public EditorCommand(
            ChatEditors editors,
            ChatEditors.Kind channels,
            ChatEditors.Kind tags,
            ChatEditors.Kind bundles,
            ChatEditors.Kind announcements) {
        this.editors = Objects.requireNonNull(editors, "editors");
        this.channels = Objects.requireNonNull(channels, "channels");
        this.tags = Objects.requireNonNull(tags, "tags");
        this.bundles = Objects.requireNonNull(bundles, "bundles");
        this.announcements = Objects.requireNonNull(announcements, "announcements");
    }

    @FromConfig(value = "channels", fallbackName = "channels", description = "Edit the channels")
    @Permission(Permissions.EDITOR_CHANNELS)
    @PlayerOnly
    public void channels(Sender sender) {
        open(sender, channels);
    }

    @FromConfig(value = "tags", fallbackName = "tags", description = "Edit the tags")
    @Permission(Permissions.EDITOR_TAGS)
    @PlayerOnly
    public void tags(Sender sender) {
        open(sender, tags);
    }

    @FromConfig(value = "announcements", fallbackName = "announcements", description = "Edit the announcements")
    @Permission(Permissions.EDITOR_ANNOUNCEMENTS)
    @PlayerOnly
    public void announcements(Sender sender) {
        open(sender, bundles);
    }

    @FromConfig(value = "announcement", fallbackName = "announcement", description = "Edit one announcement")
    @Permission(Permissions.EDITOR_ANNOUNCEMENTS)
    @PlayerOnly
    public void announcement(Sender sender) {
        open(sender, announcements);
    }

    private void open(Sender sender, ChatEditors.Kind kind) {
        Player me = sender.player().orElseThrow();
        editors.open(me, kind);
    }
}
