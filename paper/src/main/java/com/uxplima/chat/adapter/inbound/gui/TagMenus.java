package com.uxplima.chat.adapter.inbound.gui;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.bukkit.entity.Player;

import net.kyori.adventure.text.Component;

import com.uxplima.chat.adapter.inbound.command.Replies;
import com.uxplima.chat.adapter.outbound.paper.Players;
import com.uxplima.chat.application.cosmetic.Tags;
import com.uxplima.chat.application.message.MenuKeys;
import com.uxplima.chat.application.port.Chatter;
import com.uxplima.chat.application.port.TagPurchases;
import com.uxplima.chat.application.text.Escapes;
import com.uxplima.chat.domain.tag.Tag;
import com.uxplima.chat.domain.tag.TagCategory;
import com.uxplima.chat.domain.tag.TagId;
import com.uxplima.chat.domain.tag.TagState;
import com.uxplima.uxmlib.gui.style.Lore;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.runtime.MenuActionContext;
import com.uxplima.uxmlib.menu.runtime.MenuContext;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.text.Text;
import com.uxplima.uxmlib.text.message.Messages;
import com.uxplima.uxmlib.text.style.Styler;

public final class TagMenus {

    public static final String CATEGORIES = "tag-categories";
    public static final String SHELF = "tags";

    public record Shelf(TagId category) {}

    public record CategoryRow(TagCategory category) {}

    public record TagRow(Tag tag) {}

    private final Windows windows;
    private final Messages messages;
    private final Styler styler;
    private final Tags tags;
    private final TagPurchases purchases;
    private final Players players;
    private final Replies replies;
    private final Scheduler scheduler;

    @SuppressWarnings("TooManyParameters")
    public TagMenus(
            MenuBindings bindings,
            Windows windows,
            Messages messages,
            Styler styler,
            Tags tags,
            TagPurchases purchases,
            Players players,
            Replies replies,
            Scheduler scheduler) {
        this.windows = Objects.requireNonNull(windows, "windows");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.styler = Objects.requireNonNull(styler, "styler");
        this.tags = Objects.requireNonNull(tags, "tags");
        this.purchases = Objects.requireNonNull(purchases, "purchases");
        this.players = Objects.requireNonNull(players, "players");
        this.replies = Objects.requireNonNull(replies, "replies");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        Objects.requireNonNull(bindings, "bindings");
        bindings.list("chat:tag-categories", this::categories);
        bindings.list("chat:tags", this::shelf);
        bindings.condition(
                "chat:tag-categories-none",
                (context, args) -> categories(context).isEmpty());
        bindings.condition("chat:tags-none", (context, args) -> shelf(context).isEmpty());
        bindings.action("chat:tag-category", this::openCategory);
        bindings.action("chat:tag-click", this::click);
        bindings.action("chat:tag-pin", this::pin);
        bindings.action("chat:tag-clear", this::clear);
        bindings.placeholder(
                "category_icon",
                context -> context.entry(CategoryRow.class).category().icon());
        bindings.placeholder("tile_category", this::categoryTile);
        bindings.placeholder(
                "tag_icon", context -> context.entry(TagRow.class).tag().icon());
        bindings.placeholder("tag_worn", this::worn);
        bindings.placeholder("tile_tag", this::tagTile);
        bindings.placeholder("tile_tag_clear", this::clearTile);
    }

    public void open(Player player) {
        windows.open(Objects.requireNonNull(player, "player"), CATEGORIES, null);
    }

    private List<CategoryRow> categories(MenuContext context) {
        Player viewer = context.viewer();
        return tags.catalog().sortedCategories().stream()
                .filter(category -> category.permission().isBlank() || viewer.hasPermission(category.permission()))
                .map(CategoryRow::new)
                .toList();
    }

    private List<TagRow> shelf(MenuContext context) {
        Chatter viewer = players.of(context.viewer());
        return tags.shelf(viewer, context.subject(Shelf.class).category()).stream()
                .map(TagRow::new)
                .toList();
    }

    private void openCategory(MenuActionContext context) {
        TagId category = context.context().entry(CategoryRow.class).category().id();
        windows.open(context.player(), SHELF, new Shelf(category));
    }

    private void click(MenuActionContext context) {
        Player player = context.player();
        Chatter chatter = players.of(player);
        Tag tag = context.context().entry(TagRow.class).tag();
        TagId category = tag.category();
        if (tags.holds(chatter, tag)) {
            boolean wearing = tags.worn(chatter).filter(tag.id()::equals).isPresent();
            replies.send(
                    player,
                    wearing ? tags.clear(chatter) : tags.wear(chatter, tag.id().value(), Optional.empty()));
            windows.open(player, SHELF, new Shelf(category));
            return;
        }
        if (tag.price().isEmpty()) {
            replies.send(player, tags.wear(chatter, tag.id().value(), Optional.empty()));
            return;
        }
        player.closeInventory();
        scheduler.async(() -> replies.send(player, tags.buy(chatter, tag.id().value())));
    }

    private void pin(MenuActionContext context) {
        Player player = context.player();
        Tag tag = context.context().entry(TagRow.class).tag();
        tags.favourite(players.of(player), tag.id().value());
        windows.open(player, SHELF, new Shelf(tag.category()));
    }

    private void clear(MenuActionContext context) {
        Player player = context.player();
        player.closeInventory();
        replies.send(player, tags.clear(players.of(player)));
    }

    private String worn(MenuContext context) {
        Chatter viewer = players.of(context.viewer());
        TagId id = context.entry(TagRow.class).tag().id();
        return String.valueOf(tags.worn(viewer).filter(id::equals).isPresent());
    }

    private String categoryTile(MenuContext context) {
        Player viewer = context.viewer();
        Chatter chatter = players.of(viewer);
        TagCategory category = context.entry(CategoryRow.class).category();
        long held = tags.shelf(chatter, category.id()).stream()
                .filter(tag -> tags.holds(chatter, tag))
                .count();
        Component lore = Lore.of(styler.theme())
                .crumb(messages.render(viewer, MenuKeys.TAG_CATEGORY_CRUMB))
                .description(
                        messages.render(viewer, MenuKeys.LORE_DESCRIPTION),
                        messages.render(viewer, MenuKeys.TAG_CATEGORY_TEXT))
                .details(messages.render(viewer, MenuKeys.LORE_DETAILS))
                .row(messages.render(viewer, MenuKeys.TAG_CATEGORY_COUNT), Text.mini(Long.toString(held)))
                .action(messages.render(viewer, MenuKeys.TAG_CATEGORY_ACTION))
                .build();
        return TileTitles.serialize(TileTitles.titled(
                styler.theme(), context, Text.mini(messages.expandLine(viewer, category.display())), lore));
    }

    private String tagTile(MenuContext context) {
        Player viewer = context.viewer();
        Chatter chatter = players.of(viewer);
        Tag tag = context.entry(TagRow.class).tag();
        boolean holds = tags.holds(chatter, tag);
        boolean wearing = tags.worn(chatter).filter(tag.id()::equals).isPresent();
        MenuKeys state;
        MenuKeys action;
        if (tag.state() == TagState.PENDING) {
            state = MenuKeys.TAG_STATE_PENDING;
            action = MenuKeys.TAG_ACTION_LOCKED;
        } else if (wearing) {
            state = MenuKeys.TAG_STATE_WORN;
            action = MenuKeys.TAG_ACTION_TAKE_OFF;
        } else if (holds) {
            state = MenuKeys.TAG_STATE_HELD;
            action = MenuKeys.TAG_ACTION_WEAR;
        } else if (tag.price().isPresent()) {
            state = MenuKeys.TAG_STATE_FOR_SALE;
            action = MenuKeys.TAG_ACTION_BUY;
        } else {
            state = MenuKeys.TAG_STATE_LOCKED;
            action = MenuKeys.TAG_ACTION_LOCKED;
        }
        Lore lore = Lore.of(styler.theme())
                .crumb(messages.render(viewer, MenuKeys.TAG_CRUMB))
                .description(
                        messages.render(viewer, MenuKeys.LORE_DESCRIPTION), messages.render(viewer, MenuKeys.TAG_TEXT))
                .details(messages.render(viewer, MenuKeys.LORE_DETAILS));
        String rarity = tags.catalog().rarities().getOrDefault(tag.rarity(), "");
        if (!rarity.isBlank()) {
            lore = lore.row(
                    messages.render(viewer, MenuKeys.TAG_RARITY), Text.mini(messages.expandLine(viewer, rarity)));
        }
        if (tag.price().isPresent() && !holds) {
            lore = lore.row(
                    messages.render(viewer, MenuKeys.TAG_PRICE),
                    Text.mini(Escapes.escape(messages.expandLine(
                            viewer, purchases.describe(tag.price().get())))));
        }
        if (tags.pinned(chatter, tag.id())) {
            lore = lore.row(
                    messages.render(viewer, MenuKeys.STATE_LABEL), messages.render(viewer, MenuKeys.TAG_FAVOURITE));
        }
        Component built = lore.status(messages.render(viewer, MenuKeys.STATE_LABEL), messages.render(viewer, state))
                .action(messages.render(viewer, action))
                .build();
        return TileTitles.serialize(TileTitles.titled(
                styler.theme(),
                context,
                TileTitles.verbatim(Text.mini(messages.expandLine(viewer, tag.display()))),
                built));
    }

    private String clearTile(MenuContext context) {
        Player viewer = context.viewer();
        Component lore = Lore.of(styler.theme())
                .crumb(messages.render(viewer, MenuKeys.TAG_CRUMB))
                .description(
                        messages.render(viewer, MenuKeys.LORE_DESCRIPTION),
                        messages.render(viewer, MenuKeys.TAG_CLEAR_TEXT))
                .action(messages.render(viewer, MenuKeys.ACTION_CLEAR))
                .build();
        return TileTitles.serialize(
                TileTitles.titled(styler.theme(), context, messages.render(viewer, MenuKeys.TAG_CLEAR), lore));
    }
}
