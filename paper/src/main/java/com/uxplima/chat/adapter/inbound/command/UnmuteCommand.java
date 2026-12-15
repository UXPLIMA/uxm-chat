package com.uxplima.chat.adapter.inbound.command;

import java.util.Objects;

import com.uxplima.chat.application.Permissions;
import com.uxplima.chat.application.moderation.MuteService;
import com.uxplima.uxmlib.command.Sender;
import com.uxplima.uxmlib.command.annotation.annotations.Arg;
import com.uxplima.uxmlib.command.annotation.annotations.FromConfig;
import com.uxplima.uxmlib.command.annotation.annotations.Permission;
import com.uxplima.uxmlib.command.annotation.annotations.Subcommand;
import com.uxplima.uxmlib.scheduler.Scheduler;

@FromConfig(value = UnmuteCommand.KEY, fallbackName = "unmute", description = "Let a player talk again")
public final class UnmuteCommand {

    public static final String KEY = "unmute";

    private final MuteService mutes;
    private final Replies replies;
    private final Scheduler scheduler;

    public UnmuteCommand(MuteService mutes, Replies replies, Scheduler scheduler) {
        this.mutes = Objects.requireNonNull(mutes, "mutes");
        this.replies = Objects.requireNonNull(replies, "replies");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
    }

    @Subcommand("")
    @Permission(Permissions.MUTE)
    public void unmute(Sender sender, @Arg("player") String target) {
        String actor = sender.bukkit().getName();
        scheduler.async(() -> replies.send(sender.bukkit(), mutes.unmute(actor, target)));
    }
}
