package com.uxplima.chat.adapter.inbound.command;

import java.time.Duration;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.chat.application.Permissions;
import com.uxplima.chat.application.chat.Durations;
import com.uxplima.chat.application.moderation.MuteService;
import com.uxplima.uxmlib.command.Sender;
import com.uxplima.uxmlib.command.annotation.SuggestUsing;
import com.uxplima.uxmlib.command.annotation.annotations.Arg;
import com.uxplima.uxmlib.command.annotation.annotations.FromConfig;
import com.uxplima.uxmlib.command.annotation.annotations.Permission;
import com.uxplima.uxmlib.command.annotation.annotations.Subcommand;
import com.uxplima.uxmlib.scheduler.Scheduler;

@FromConfig(value = MuteCommand.KEY, fallbackName = "mute", description = "Stop a player from talking")
public final class MuteCommand {

    public static final String KEY = "mute";

    private final MuteService mutes;
    private final Replies replies;
    private final Scheduler scheduler;

    public MuteCommand(MuteService mutes, Replies replies, Scheduler scheduler) {
        this.mutes = Objects.requireNonNull(mutes, "mutes");
        this.replies = Objects.requireNonNull(replies, "replies");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
    }

    @Subcommand("")
    @Permission(Permissions.MUTE)
    public void mute(
            Sender sender,
            @Arg("player") @SuggestUsing(NetworkNames.KEY) String target,
            @Arg(value = "time and reason", optional = true, greedy = true) String rest) {
        String written = rest.strip();
        int space = written.indexOf(' ');
        String first = space < 0 ? written : written.substring(0, space);
        Optional<Duration> length = Durations.parse(first);
        String reason = length.isPresent()
                ? (space < 0 ? "" : written.substring(space + 1).strip())
                : written;
        String actor = sender.bukkit().getName();
        scheduler.async(
                () -> replies.send(sender.bukkit(), mutes.mute(actor, target, length.orElse(Duration.ZERO), reason)));
    }
}
