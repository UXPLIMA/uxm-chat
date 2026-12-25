package com.uxplima.chat.adapter.inbound.command;

import java.util.Objects;
import java.util.Optional;

import com.uxplima.chat.application.Permissions;
import com.uxplima.chat.application.message.ChatKeys;
import com.uxplima.chat.application.port.NameIndex;
import com.uxplima.chat.application.staff.ChatLogView;
import com.uxplima.uxmlib.command.Sender;
import com.uxplima.uxmlib.command.annotation.SuggestUsing;
import com.uxplima.uxmlib.command.annotation.annotations.Arg;
import com.uxplima.uxmlib.command.annotation.annotations.FromConfig;
import com.uxplima.uxmlib.command.annotation.annotations.Permission;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.text.Text;

@FromConfig(value = ChatLogCommand.KEY, fallbackName = "chatlog", description = "Read what was said")
public final class ChatLogCommand {

    public static final String KEY = "chatlog";

    private final ChatLogView view;
    private final NameIndex names;
    private final Replies replies;
    private final Scheduler scheduler;

    public ChatLogCommand(ChatLogView view, NameIndex names, Replies replies, Scheduler scheduler) {
        this.view = Objects.requireNonNull(view, "view");
        this.names = Objects.requireNonNull(names, "names");
        this.replies = Objects.requireNonNull(replies, "replies");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
    }

    @FromConfig(value = "player", fallbackName = "player", description = "Read what a player said")
    @Permission(Permissions.CHATLOG)
    public void player(
            Sender sender,
            @Arg("player") @SuggestUsing(NetworkNames.KEY) String name,
            @Arg(value = "page", optional = true, def = "1", min = 1) int page) {
        scheduler.async(() -> names.byName(name)
                .ifPresentOrElse(
                        record -> view.lines(Optional.of(record.id()), Optional.empty(), page)
                                .forEach(line -> replies.send(sender.bukkit(), line)),
                        () -> replies.messages()
                                .send(sender.bukkit(), ChatKeys.PLAYER_UNKNOWN, Text.placeholder("input", name))));
    }

    @FromConfig(value = "search", fallbackName = "search", description = "Search the chat log for words")
    @Permission(Permissions.CHATLOG)
    public void search(Sender sender, @Arg(value = "words", greedy = true) String words) {
        scheduler.async(() -> view.lines(Optional.empty(), Optional.of(words), 1)
                .forEach(line -> replies.send(sender.bukkit(), line)));
    }

    @FromConfig(value = "audit", fallbackName = "audit", description = "Read what staff did")
    @Permission(Permissions.AUDIT)
    public void audit(Sender sender, @Arg(value = "page", optional = true, def = "1", min = 1) int page) {
        scheduler.async(
                () -> view.actions(Optional.empty(), page).forEach(line -> replies.send(sender.bukkit(), line)));
    }
}
