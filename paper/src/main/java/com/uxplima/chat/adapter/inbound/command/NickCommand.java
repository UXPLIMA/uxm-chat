package com.uxplima.chat.adapter.inbound.command;

import java.util.Objects;

import org.bukkit.entity.Player;

import com.uxplima.chat.adapter.outbound.paper.Players;
import com.uxplima.chat.application.Permissions;
import com.uxplima.chat.application.message.ChatKeys;
import com.uxplima.chat.application.social.Nicks;
import com.uxplima.uxmlib.command.Sender;
import com.uxplima.uxmlib.command.annotation.PlayerNames;
import com.uxplima.uxmlib.command.annotation.SuggestUsing;
import com.uxplima.uxmlib.command.annotation.annotations.Arg;
import com.uxplima.uxmlib.command.annotation.annotations.FromConfig;
import com.uxplima.uxmlib.command.annotation.annotations.Permission;
import com.uxplima.uxmlib.command.annotation.annotations.PlayerOnly;
import com.uxplima.uxmlib.command.annotation.annotations.Subcommand;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.text.Text;

@FromConfig(value = NickCommand.KEY, fallbackName = "nick", description = "Choose the name you go by in chat")
public final class NickCommand {

    public static final String KEY = "nick";

    private final Nicks nicks;
    private final Players players;
    private final Replies replies;
    private final Scheduler scheduler;

    public NickCommand(Nicks nicks, Players players, Replies replies, Scheduler scheduler) {
        this.nicks = Objects.requireNonNull(nicks, "nicks");
        this.players = Objects.requireNonNull(players, "players");
        this.replies = Objects.requireNonNull(replies, "replies");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
    }

    @Subcommand("")
    @Permission(Permissions.NICK)
    @PlayerOnly
    public void set(Sender sender, @Arg("nick") String nick) {
        Player me = sender.player().orElseThrow();
        var chatter = players.of(me);
        scheduler.async(() -> replies.send(me, nicks.set(chatter, me.getUniqueId(), me.getName(), nick)));
    }

    @FromConfig(value = "off", fallbackName = "off", description = "Go by your own name again")
    @Permission(Permissions.NICK)
    @PlayerOnly
    public void off(Sender sender) {
        Player me = sender.player().orElseThrow();
        replies.send(me, nicks.clear(me.getUniqueId()));
    }

    @FromConfig(value = "player", fallbackName = "player", description = "Set another player's nick")
    @Permission(Permissions.NICK_OTHERS)
    @PlayerOnly
    public void other(
            Sender sender, @Arg("player") @SuggestUsing(PlayerNames.KEY) String name, @Arg("nick") String nick) {
        Player me = sender.player().orElseThrow();
        var target = players.byName(name);
        if (target.isEmpty()) {
            replies.messages().send(me, ChatKeys.PLAYER_UNKNOWN, Text.placeholder("input", name));
            return;
        }
        var chatter = players.of(me);
        scheduler.async(() -> replies.send(
                me, nicks.set(chatter, target.get().id(), target.get().name(), nick)));
    }

    @FromConfig(value = "realname", fallbackName = "realname", description = "Who goes by a nick")
    @Permission(Permissions.NICK_REALNAME)
    public void realName(Sender sender, @Arg("nick") String nick) {
        replies.send(sender.bukkit(), nicks.realName(nick));
    }
}
