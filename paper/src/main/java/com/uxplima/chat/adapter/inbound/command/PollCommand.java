package com.uxplima.chat.adapter.inbound.command;

import java.time.Duration;
import java.util.Objects;

import com.uxplima.chat.application.Permissions;
import com.uxplima.chat.application.staff.Polls;
import com.uxplima.uxmlib.command.Sender;
import com.uxplima.uxmlib.command.annotation.annotations.Arg;
import com.uxplima.uxmlib.command.annotation.annotations.FromConfig;
import com.uxplima.uxmlib.command.annotation.annotations.Permission;

@FromConfig(value = PollCommand.KEY, fallbackName = "poll", description = "Ask the server a question")
public final class PollCommand {

    public static final String KEY = "poll";

    private final Polls polls;
    private final Replies replies;

    public PollCommand(Polls polls, Replies replies) {
        this.polls = Objects.requireNonNull(polls, "polls");
        this.replies = Objects.requireNonNull(replies, "replies");
    }

    @FromConfig(value = "start", fallbackName = "start", description = "Start a poll")
    @Permission(Permissions.POLL)
    public void start(
            Sender sender,
            @Arg(value = "seconds", min = 10, max = 3600) int seconds,
            @Arg(value = "question and answers", greedy = true) String text) {
        polls.start(sender.bukkit().getName(), Duration.ofSeconds(seconds), text)
                .ifPresent(reply -> replies.send(sender.bukkit(), reply));
    }

    @FromConfig(value = "end", fallbackName = "end", description = "End the poll now")
    @Permission(Permissions.POLL)
    public void end(Sender sender) {
        polls.end().ifPresent(reply -> replies.send(sender.bukkit(), reply));
    }
}
