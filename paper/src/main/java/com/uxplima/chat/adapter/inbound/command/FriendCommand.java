package com.uxplima.chat.adapter.inbound.command;

import java.util.List;
import java.util.Objects;

import org.bukkit.entity.Player;

import com.uxplima.chat.adapter.outbound.paper.Players;
import com.uxplima.chat.application.Permissions;
import com.uxplima.chat.application.message.SocialKeys;
import com.uxplima.chat.application.social.Friends;
import com.uxplima.uxmlib.command.Sender;
import com.uxplima.uxmlib.command.annotation.SuggestUsing;
import com.uxplima.uxmlib.command.annotation.annotations.Arg;
import com.uxplima.uxmlib.command.annotation.annotations.FromConfig;
import com.uxplima.uxmlib.command.annotation.annotations.Permission;
import com.uxplima.uxmlib.command.annotation.annotations.PlayerOnly;
import com.uxplima.uxmlib.command.annotation.annotations.Subcommand;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.text.Text;

@FromConfig(value = FriendCommand.KEY, fallbackName = "friend", description = "Your friends on the network")
public final class FriendCommand {

    public static final String KEY = "friend";

    private final Friends friends;
    private final Players players;
    private final Replies replies;
    private final Scheduler scheduler;
    private final java.util.function.Consumer<Player> menu;

    public FriendCommand(
            Friends friends,
            Players players,
            Replies replies,
            Scheduler scheduler,
            java.util.function.Consumer<Player> menu) {
        this.friends = Objects.requireNonNull(friends, "friends");
        this.players = Objects.requireNonNull(players, "players");
        this.replies = Objects.requireNonNull(replies, "replies");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.menu = Objects.requireNonNull(menu, "menu");
    }

    @Subcommand("")
    @Permission(Permissions.FRIEND)
    @PlayerOnly
    public void root(Sender sender) {
        menu.accept(sender.player().orElseThrow());
    }

    @FromConfig(value = "add", fallbackName = "add", description = "Ask a player to be friends")
    @Permission(Permissions.FRIEND)
    @PlayerOnly
    public void add(Sender sender, @Arg("player") @SuggestUsing(NetworkNames.KEY) String target) {
        Player me = sender.player().orElseThrow();
        var chatter = players.of(me);
        scheduler.async(() -> replies.send(me, friends.request(chatter, target)));
    }

    @FromConfig(value = "accept", fallbackName = "accept", description = "Accept a friend request")
    @Permission(Permissions.FRIEND)
    @PlayerOnly
    public void accept(Sender sender, @Arg("player") String from) {
        Player me = sender.player().orElseThrow();
        var chatter = players.of(me);
        scheduler.async(() -> replies.send(me, friends.accept(chatter, from)));
    }

    @FromConfig(value = "deny", fallbackName = "deny", description = "Turn down a friend request")
    @Permission(Permissions.FRIEND)
    @PlayerOnly
    public void deny(Sender sender, @Arg("player") String from) {
        Player me = sender.player().orElseThrow();
        var chatter = players.of(me);
        scheduler.async(() -> replies.send(me, friends.deny(chatter, from)));
    }

    @FromConfig(value = "remove", fallbackName = "remove", description = "Stop being friends")
    @Permission(Permissions.FRIEND)
    @PlayerOnly
    public void remove(Sender sender, @Arg("player") String friend) {
        Player me = sender.player().orElseThrow();
        var chatter = players.of(me);
        scheduler.async(() -> replies.send(me, friends.remove(chatter, friend)));
    }

    @FromConfig(value = "favourite", fallbackName = "favourite", description = "Pin a friend to the top")
    @Permission(Permissions.FRIEND)
    @PlayerOnly
    public void favourite(Sender sender, @Arg("player") String friend) {
        Player me = sender.player().orElseThrow();
        var chatter = players.of(me);
        scheduler.async(() -> replies.send(me, friends.favourite(chatter, friend)));
    }

    @FromConfig(value = "list", fallbackName = "list", description = "Your friends and where they are")
    @Permission(Permissions.FRIEND)
    @PlayerOnly
    public void list(Sender sender) {
        Player me = sender.player().orElseThrow();
        scheduler.async(() -> {
            List<Friends.Line> lines = friends.list(me.getUniqueId());
            if (lines.isEmpty()) {
                replies.messages().send(me, SocialKeys.FRIEND_LIST_EMPTY);
                return;
            }
            replies.messages().send(me, SocialKeys.FRIEND_LIST_HEADER);
            for (Friends.Line line : lines) {
                if (line.server().isPresent()) {
                    replies.messages()
                            .send(
                                    me,
                                    SocialKeys.FRIEND_LIST_ONLINE,
                                    Text.placeholder("player", line.name()),
                                    Text.placeholder("server", line.server().get()));
                } else {
                    replies.messages()
                            .send(me, SocialKeys.FRIEND_LIST_OFFLINE, Text.placeholder("player", line.name()));
                }
            }
        });
    }

    @FromConfig(value = "requests", fallbackName = "requests", description = "Who asked to be your friend")
    @Permission(Permissions.FRIEND)
    @PlayerOnly
    public void requests(Sender sender) {
        Player me = sender.player().orElseThrow();
        scheduler.async(() -> {
            replies.messages().send(me, SocialKeys.FRIEND_REQUESTS_HEADER);
            for (String name : friends.requests(me.getUniqueId())) {
                replies.messages().send(me, SocialKeys.FRIEND_LIST_OFFLINE, Text.placeholder("player", name));
            }
        });
    }
}
