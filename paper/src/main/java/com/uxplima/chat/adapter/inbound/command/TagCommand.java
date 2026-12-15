package com.uxplima.chat.adapter.inbound.command;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.bukkit.entity.Player;

import com.uxplima.chat.adapter.outbound.paper.Players;
import com.uxplima.chat.application.Permissions;
import com.uxplima.chat.application.cosmetic.Tags;
import com.uxplima.chat.application.message.ChatKeys;
import com.uxplima.chat.application.message.CosmeticKeys;
import com.uxplima.chat.application.port.Chatter;
import com.uxplima.chat.application.port.NameIndex;
import com.uxplima.chat.application.port.TagPurchases;
import com.uxplima.chat.domain.tag.Tag;
import com.uxplima.chat.domain.tag.TagCategory;
import com.uxplima.uxmlib.command.Sender;
import com.uxplima.uxmlib.command.annotation.SuggestUsing;
import com.uxplima.uxmlib.command.annotation.annotations.Arg;
import com.uxplima.uxmlib.command.annotation.annotations.FromConfig;
import com.uxplima.uxmlib.command.annotation.annotations.Permission;
import com.uxplima.uxmlib.command.annotation.annotations.PlayerOnly;
import com.uxplima.uxmlib.command.annotation.annotations.Subcommand;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.text.Text;

@FromConfig(value = TagCommand.KEY, fallbackName = "tag", description = "The tag in front of your name")
public final class TagCommand {

    public static final String KEY = "tag";
    public static final String TAGS = "uxmchat:tags";

    private final Tags tags;
    private final TagPurchases purchases;
    private final Players players;
    private final NameIndex names;
    private final Replies replies;
    private final Scheduler scheduler;
    private final java.util.function.Consumer<Player> menu;

    @SuppressWarnings("TooManyParameters")
    public TagCommand(
            Tags tags,
            TagPurchases purchases,
            Players players,
            NameIndex names,
            Replies replies,
            Scheduler scheduler,
            java.util.function.Consumer<Player> menu) {
        this.tags = Objects.requireNonNull(tags, "tags");
        this.purchases = Objects.requireNonNull(purchases, "purchases");
        this.players = Objects.requireNonNull(players, "players");
        this.names = Objects.requireNonNull(names, "names");
        this.replies = Objects.requireNonNull(replies, "replies");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.menu = Objects.requireNonNull(menu, "menu");
    }

    @Subcommand("")
    @Permission(Permissions.TAG)
    @PlayerOnly
    public void root(Sender sender) {
        menu.accept(sender.player().orElseThrow());
    }

    @FromConfig(value = "list", fallbackName = "list", description = "Every tag you can see")
    @Permission(Permissions.TAG)
    @PlayerOnly
    public void list(Sender sender) {
        Player me = sender.player().orElseThrow();
        Chatter chatter = players.of(me);
        replies.messages().send(me, CosmeticKeys.TAG_LIST_HEADER);
        for (TagCategory category : tags.catalog().sortedCategories()) {
            for (Tag tag : tags.shelf(chatter, category.id())) {
                send(me, chatter, tag);
            }
        }
    }

    @FromConfig(value = "wear", fallbackName = "wear", description = "Wear a tag you hold")
    @Permission(Permissions.TAG)
    @PlayerOnly
    public void wear(
            Sender sender,
            @Arg("tag") @SuggestUsing(TAGS) String tag,
            @Arg(value = "variant", optional = true) String variant) {
        Player me = sender.player().orElseThrow();
        replies.send(me, tags.wear(players.of(me), tag, variant.isBlank() ? Optional.empty() : Optional.of(variant)));
    }

    @FromConfig(value = "clear", fallbackName = "clear", description = "Take your tag off")
    @Permission(Permissions.TAG)
    @PlayerOnly
    public void clear(Sender sender) {
        Player me = sender.player().orElseThrow();
        replies.send(me, tags.clear(players.of(me)));
    }

    @FromConfig(value = "buy", fallbackName = "buy", description = "Buy a tag")
    @Permission(Permissions.TAG_BUY)
    @PlayerOnly
    public void buy(Sender sender, @Arg("tag") @SuggestUsing(TAGS) String tag) {
        Player me = sender.player().orElseThrow();
        Chatter chatter = players.of(me);
        scheduler.async(() -> replies.send(me, tags.buy(chatter, tag)));
    }

    @FromConfig(value = "favourite", fallbackName = "favourite", description = "Pin a tag to the top")
    @Permission(Permissions.TAG)
    @PlayerOnly
    public void favourite(Sender sender, @Arg("tag") @SuggestUsing(TAGS) String tag) {
        Player me = sender.player().orElseThrow();
        replies.send(me, tags.favourite(players.of(me), tag));
    }

    @FromConfig(value = "search", fallbackName = "search", description = "Find a tag by its name")
    @Permission(Permissions.TAG)
    @PlayerOnly
    public void search(Sender sender, @Arg(value = "text", greedy = true) String text) {
        Player me = sender.player().orElseThrow();
        Chatter chatter = players.of(me);
        List<Tag> found = tags
                .catalog()
                .search(text, source -> Text.plain(Text.mini(replies.messages().expandLine(me, source))))
                .stream()
                .filter(tag -> tags.shows(chatter, tag))
                .toList();
        if (found.isEmpty()) {
            replies.messages().send(me, CosmeticKeys.TAG_SEARCH_NONE, Text.placeholder("input", text));
            return;
        }
        replies.messages().send(me, CosmeticKeys.TAG_LIST_HEADER);
        found.forEach(tag -> send(me, chatter, tag));
    }

    @FromConfig(value = "make", fallbackName = "make", description = "Make a tag of your own")
    @Permission(Tags.MAKE)
    @PlayerOnly
    public void make(Sender sender, @Arg(value = "text", greedy = true) String text) {
        Player me = sender.player().orElseThrow();
        Chatter chatter = players.of(me);
        scheduler.async(() -> replies.send(me, tags.make(chatter, text)));
    }

    @FromConfig(value = "pending", fallbackName = "pending", description = "Tags that wait for approval")
    @Permission(Tags.STAFF)
    public void pending(Sender sender) {
        replies.messages().send(sender.bukkit(), CosmeticKeys.TAG_PENDING_HEADER);
        scheduler.async(() -> {
            for (Tag tag : tags.pending()) {
                String author = tag.author()
                        .flatMap(names::byId)
                        .map(record -> record.name())
                        .orElse("?");
                replies.messages()
                        .send(
                                sender.bukkit(),
                                CosmeticKeys.TAG_PENDING_ENTRY,
                                Text.placeholder("id", tag.id().value()),
                                Text.placeholder("player", author),
                                Text.parsed("tag", replies.messages().expandLine(sender.bukkit(), tag.display())));
            }
        });
    }

    @FromConfig(value = "approve", fallbackName = "approve", description = "Approve a player's tag")
    @Permission(Tags.STAFF)
    public void approve(Sender sender, @Arg("tag") String tag) {
        scheduler.async(() -> replies.send(sender.bukkit(), tags.review(tag, true)));
    }

    @FromConfig(value = "deny", fallbackName = "deny", description = "Turn down a player's tag")
    @Permission(Tags.STAFF)
    public void deny(Sender sender, @Arg("tag") String tag) {
        scheduler.async(() -> replies.send(sender.bukkit(), tags.review(tag, false)));
    }

    @FromConfig(value = "give", fallbackName = "give", description = "Give a player a tag")
    @Permission(Permissions.TAG_GIVE)
    public void give(
            Sender sender,
            @Arg("player") @SuggestUsing(NetworkNames.KEY) String player,
            @Arg("tag") @SuggestUsing(TAGS) String tag) {
        grant(sender, player, tag, true);
    }

    @FromConfig(value = "take", fallbackName = "take", description = "Take a tag from a player")
    @Permission(Permissions.TAG_GIVE)
    public void take(
            Sender sender,
            @Arg("player") @SuggestUsing(NetworkNames.KEY) String player,
            @Arg("tag") @SuggestUsing(TAGS) String tag) {
        grant(sender, player, tag, false);
    }

    private void grant(Sender sender, String player, String tag, boolean give) {
        scheduler.async(() -> names.byName(player)
                .ifPresentOrElse(
                        record -> replies.send(sender.bukkit(), tags.grant(record.id(), record.name(), tag, give)),
                        () -> replies.messages()
                                .send(sender.bukkit(), ChatKeys.PLAYER_UNKNOWN, Text.placeholder("input", player))));
    }

    private void send(Player me, Chatter chatter, Tag tag) {
        var state = tags.holds(chatter, tag)
                ? CosmeticKeys.TAG_STATE_HELD
                : tag.price().isPresent() ? CosmeticKeys.TAG_STATE_PRICE : CosmeticKeys.TAG_STATE_LOCKED;
        String price = tag.price().map(purchases::describe).orElse("");
        replies.messages()
                .send(
                        me,
                        CosmeticKeys.TAG_LIST_ENTRY,
                        Text.placeholder("id", tag.id().value()),
                        Text.parsed("tag", replies.messages().expandLine(me, tag.display())),
                        Text.component(
                                "state", replies.messages().render(me, state, Text.placeholder("price", price))));
    }
}
