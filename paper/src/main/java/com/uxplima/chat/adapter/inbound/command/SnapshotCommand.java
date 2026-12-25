package com.uxplima.chat.adapter.inbound.command;

import java.util.Objects;
import java.util.UUID;

import org.bukkit.entity.Player;

import com.uxplima.chat.adapter.inbound.gui.SnapshotWindow;
import com.uxplima.chat.application.Permissions;
import com.uxplima.chat.application.Reply;
import com.uxplima.chat.application.message.SnapshotKeys;
import com.uxplima.chat.application.snapshot.Snapshots;
import com.uxplima.uxmlib.command.Sender;
import com.uxplima.uxmlib.command.annotation.annotations.Arg;
import com.uxplima.uxmlib.command.annotation.annotations.FromConfig;
import com.uxplima.uxmlib.command.annotation.annotations.Permission;
import com.uxplima.uxmlib.command.annotation.annotations.PlayerOnly;
import com.uxplima.uxmlib.command.annotation.annotations.Subcommand;
import com.uxplima.uxmlib.scheduler.Scheduler;

@FromConfig(
        value = SnapshotCommand.KEY,
        fallbackName = "chatsnapshot",
        description = "Open an item or inventory shown in chat")
public final class SnapshotCommand {

    public static final String KEY = "snapshot";

    private final Snapshots snapshots;
    private final SnapshotWindow window;
    private final Scheduler scheduler;
    private final Replies replies;

    public SnapshotCommand(Snapshots snapshots, SnapshotWindow window, Scheduler scheduler, Replies replies) {
        this.snapshots = Objects.requireNonNull(snapshots, "snapshots");
        this.window = Objects.requireNonNull(window, "window");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.replies = Objects.requireNonNull(replies, "replies");
    }

    @Subcommand("")
    @Permission(Permissions.SNAPSHOT_VIEW)
    @PlayerOnly
    public void open(Sender sender, @Arg("id") String id) {
        Player me = sender.player().orElseThrow();
        UUID snapshot;
        try {
            snapshot = UUID.fromString(id);
        } catch (IllegalArgumentException notAnId) {
            replies.send(me, Reply.of(SnapshotKeys.GONE));
            return;
        }
        scheduler.async(() -> snapshots
                .find(snapshot)
                .ifPresentOrElse(
                        found -> scheduler.entity(me, () -> window.open(me, found)),
                        () -> replies.send(me, Reply.of(SnapshotKeys.GONE))));
    }
}
