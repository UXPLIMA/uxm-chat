package com.uxplima.chat.adapter.inbound.gui;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.BooleanSupplier;

import org.bukkit.entity.Player;

import net.kyori.adventure.text.Component;

import com.uxplima.chat.adapter.inbound.command.Replies;
import com.uxplima.chat.adapter.outbound.paper.Players;
import com.uxplima.chat.application.Permissions;
import com.uxplima.chat.application.chat.ReaderBuffer;
import com.uxplima.chat.application.message.MenuKeys;
import com.uxplima.chat.application.port.Chatter;
import com.uxplima.chat.application.port.Roster;
import com.uxplima.chat.application.social.Friends;
import com.uxplima.chat.application.social.Ignores;
import com.uxplima.chat.application.social.PrivateMessages;
import com.uxplima.chat.domain.social.IgnoreMode;
import com.uxplima.uxmlib.gui.input.InputRequest;
import com.uxplima.uxmlib.gui.style.Lore;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.property.CatalogTextPrompt;
import com.uxplima.uxmlib.menu.runtime.MenuActionContext;
import com.uxplima.uxmlib.menu.runtime.MenuContext;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.text.Text;
import com.uxplima.uxmlib.text.message.Messages;
import com.uxplima.uxmlib.text.style.Styler;

public final class SocialMenus {

    public static final String FRIENDS = "friends";
    public static final String RECENT = "recent";

    private static final String INPUT_KEY = "chat.message";
    private static final int RECENT_LINES = 5;
    private static final String MESSAGE_PERMISSION = Permissions.MSG;
    private static final String IGNORE_PERMISSION = Permissions.IGNORE;

    public record FriendsView(List<Friends.Line> lines) {

        public FriendsView {
            lines = List.copyOf(lines);
        }
    }

    public record RecentRow(UUID sender, String name, String plain) {}

    private final Windows windows;
    private final Messages messages;
    private final Styler styler;
    private final Friends friends;
    private final PrivateMessages privateMessages;
    private final Ignores ignores;
    private final ReaderBuffer buffer;
    private final Roster roster;
    private final Players players;
    private final Replies replies;
    private final CatalogTextPrompt prompt;
    private final Scheduler scheduler;
    private final BooleanSupplier messagesOn;
    private final BooleanSupplier ignoresOn;

    @SuppressWarnings("TooManyParameters")
    public SocialMenus(
            MenuBindings bindings,
            Windows windows,
            Messages messages,
            Styler styler,
            Friends friends,
            PrivateMessages privateMessages,
            Ignores ignores,
            ReaderBuffer buffer,
            Roster roster,
            Players players,
            Replies replies,
            CatalogTextPrompt prompt,
            Scheduler scheduler,
            BooleanSupplier messagesOn,
            BooleanSupplier ignoresOn) {
        this.windows = Objects.requireNonNull(windows, "windows");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.styler = Objects.requireNonNull(styler, "styler");
        this.friends = Objects.requireNonNull(friends, "friends");
        this.privateMessages = Objects.requireNonNull(privateMessages, "privateMessages");
        this.ignores = Objects.requireNonNull(ignores, "ignores");
        this.buffer = Objects.requireNonNull(buffer, "buffer");
        this.roster = Objects.requireNonNull(roster, "roster");
        this.players = Objects.requireNonNull(players, "players");
        this.replies = Objects.requireNonNull(replies, "replies");
        this.prompt = Objects.requireNonNull(prompt, "prompt");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.messagesOn = Objects.requireNonNull(messagesOn, "messagesOn");
        this.ignoresOn = Objects.requireNonNull(ignoresOn, "ignoresOn");
        Objects.requireNonNull(bindings, "bindings");
        bindings.list(
                "chat:friends", context -> context.subject(FriendsView.class).lines());
        bindings.condition(
                "chat:friends-none",
                (context, args) -> context.subject(FriendsView.class).lines().isEmpty());
        bindings.action(
                "chat:friend-message",
                context -> message(context.player(), friend(context).name()));
        bindings.action("chat:friend-pin", this::pin);
        bindings.placeholder("tile_friend", this::friendTile);
        bindings.list("chat:recent", this::recent);
        bindings.action(
                "chat:recent-answer",
                context -> message(context.player(), line(context).name()));
        bindings.condition(
                "chat:recent-none", (context, args) -> recent(context).isEmpty());
        bindings.action("chat:recent-ignore", this::ignore);
        bindings.placeholder("tile_recent", this::recentTile);
    }

    public void openFriends(Player player) {
        UUID id = player.getUniqueId();
        scheduler.async(() -> {
            FriendsView view = new FriendsView(friends.list(id));
            scheduler.entity(player, () -> windows.open(player, FRIENDS, view));
        });
    }

    public void openRecent(Player player) {
        windows.open(Objects.requireNonNull(player, "player"), RECENT, null);
    }

    private List<RecentRow> recent(MenuContext context) {
        return buffer.recent(context.viewer().getUniqueId(), RECENT_LINES).stream()
                .filter(entry -> entry.sender() != null)
                .map(entry -> {
                    UUID sender = Objects.requireNonNull(entry.sender());
                    String name = roster.byId(sender).map(Roster.Entry::name).orElse("?");
                    return new RecentRow(sender, name, entry.plain());
                })
                .toList();
    }

    private void message(Player player, String name) {
        player.closeInventory();
        if (!messagesOn.getAsBoolean() || !player.hasPermission(MESSAGE_PERMISSION)) {
            messages.send(player, MenuKeys.NOT_ALLOWED);
            return;
        }
        prompt.prompt(
                player,
                InputRequest.of(INPUT_KEY, MenuKeys.MESSAGE_PROMPT.path()),
                written -> {
                    Chatter chatter = players.of(player);
                    scheduler.async(() -> privateMessages.send(chatter, name, written));
                },
                () -> {});
    }

    private void pin(MenuActionContext context) {
        Player player = context.player();
        Chatter chatter = players.of(player);
        String name = friend(context.context()).name();
        scheduler.async(() -> {
            replies.send(player, friends.favourite(chatter, name));
            scheduler.entity(player, () -> openFriends(player));
        });
    }

    private void ignore(MenuActionContext context) {
        Player player = context.player();
        player.closeInventory();
        if (!ignoresOn.getAsBoolean() || !player.hasPermission(IGNORE_PERMISSION)) {
            messages.send(player, MenuKeys.NOT_ALLOWED);
            return;
        }
        Chatter chatter = players.of(player);
        String name = line(context.context()).name();
        scheduler.async(() -> replies.send(player, ignores.ignore(chatter, name, IgnoreMode.ALL)));
    }

    private String friendTile(MenuContext context) {
        Player viewer = context.viewer();
        Friends.Line line = friend(context);
        Optional<String> server = line.server();
        Lore lore = Lore.of(styler.theme())
                .crumb(messages.render(viewer, MenuKeys.FRIEND_CRUMB))
                .details(messages.render(viewer, MenuKeys.LORE_DETAILS))
                .row(
                        messages.render(viewer, MenuKeys.FRIEND_SERVER),
                        server.map(name -> TileTitles.verbatim(Text.mini(name)))
                                .orElseGet(() -> messages.render(viewer, MenuKeys.FRIEND_OFFLINE)));
        if (line.favourite()) {
            lore = lore.row(
                    messages.render(viewer, MenuKeys.STATE_LABEL), messages.render(viewer, MenuKeys.FRIEND_PINNED));
        }
        Component built =
                lore.action(messages.render(viewer, MenuKeys.FRIEND_ACTION)).build();
        return TileTitles.serialize(
                TileTitles.titled(styler.theme(), context, TileTitles.verbatim(line.name()), built));
    }

    private String recentTile(MenuContext context) {
        Player viewer = context.viewer();
        RecentRow row = line(context);
        Component lore = Lore.of(styler.theme())
                .crumb(messages.render(viewer, MenuKeys.RECENT_CRUMB))
                .description(messages.render(viewer, MenuKeys.LORE_DESCRIPTION), TileTitles.verbatim(row.plain()))
                .details(messages.render(viewer, MenuKeys.LORE_DETAILS))
                .row(messages.render(viewer, MenuKeys.RECENT_FROM), TileTitles.verbatim(row.name()))
                .action(messages.render(viewer, MenuKeys.RECENT_ACTION))
                .build();
        return TileTitles.serialize(TileTitles.titled(styler.theme(), context, TileTitles.verbatim(row.name()), lore));
    }

    private static Friends.Line friend(MenuContext context) {
        return context.entry(Friends.Line.class);
    }

    private static Friends.Line friend(MenuActionContext context) {
        return friend(context.context());
    }

    private static RecentRow line(MenuContext context) {
        return context.entry(RecentRow.class);
    }

    private static RecentRow line(MenuActionContext context) {
        return line(context.context());
    }
}
