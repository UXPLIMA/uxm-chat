package com.uxplima.chat.adapter.inbound.command;

import java.time.Duration;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import net.kyori.adventure.bossbar.BossBar;

import com.uxplima.chat.application.Permissions;
import com.uxplima.chat.application.message.ChatKeys;
import com.uxplima.chat.application.message.StaffKeys;
import com.uxplima.uxmlib.command.Sender;
import com.uxplima.uxmlib.command.annotation.SuggestUsing;
import com.uxplima.uxmlib.command.annotation.annotations.Arg;
import com.uxplima.uxmlib.command.annotation.annotations.FromConfig;
import com.uxplima.uxmlib.command.annotation.annotations.Permission;
import com.uxplima.uxmlib.command.annotation.annotations.Subcommand;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.text.Text;

@FromConfig(value = BossBarCommand.KEY, fallbackName = "bossbar", description = "Show a boss bar to players")
public final class BossBarCommand {

    public static final String KEY = "bossbar";
    public static final String COLOURS = "uxmchat:bar-colours";

    private final Replies replies;
    private final Scheduler scheduler;

    public BossBarCommand(Replies replies, Scheduler scheduler) {
        this.replies = Objects.requireNonNull(replies, "replies");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
    }

    @Subcommand("")
    @Permission(Permissions.BOSSBAR)
    public void show(
            Sender sender,
            @Arg("player") @SuggestUsing(com.uxplima.uxmlib.command.annotation.PlayerNames.KEY) String target,
            @Arg(value = "seconds", min = 1, max = 3600) int seconds,
            @Arg("colour") @SuggestUsing(COLOURS) String colour,
            @Arg(value = "text", greedy = true) String text) {
        List<? extends Player> to;
        if (target.equalsIgnoreCase("all")) {
            to = List.copyOf(Bukkit.getOnlinePlayers());
        } else {
            Player one = Bukkit.getPlayerExact(target);
            if (one == null) {
                replies.messages().send(sender.bukkit(), ChatKeys.PLAYER_UNKNOWN, Text.placeholder("input", target));
                return;
            }
            to = List.of(one);
        }
        BossBar.Color barColour;
        try {
            barColour = BossBar.Color.valueOf(colour.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException unknown) {
            barColour = BossBar.Color.WHITE;
        }
        BossBar bar = BossBar.bossBar(Text.mini(text), 1.0f, barColour, BossBar.Overlay.PROGRESS);
        to.forEach(player -> player.showBossBar(bar));
        to.forEach(player -> scheduler.entityLater(player, Duration.ofSeconds(seconds), () -> player.hideBossBar(bar)));
        replies.messages()
                .send(sender.bukkit(), StaffKeys.BOSSBAR_SENT, Text.placeholder("count", Integer.toString(to.size())));
    }
}
