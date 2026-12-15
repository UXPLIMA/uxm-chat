package com.uxplima.chat.application.cosmetic;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

import com.uxplima.chat.application.Permissions;
import com.uxplima.chat.application.Reply;
import com.uxplima.chat.application.chat.ChatService;
import com.uxplima.chat.application.message.CosmeticKeys;
import com.uxplima.chat.application.port.Chatter;
import com.uxplima.chat.application.port.ChoiceMoments;
import com.uxplima.chat.application.port.ChoiceMoments.Moment;
import com.uxplima.chat.application.port.StaffNotifier;
import com.uxplima.chat.application.port.TagProfileStore;
import com.uxplima.chat.application.port.TagPurchases;
import com.uxplima.chat.application.social.Screen;
import com.uxplima.chat.application.text.ColourCodes;
import com.uxplima.chat.application.text.Worded;
import com.uxplima.chat.domain.tag.Tag;
import com.uxplima.chat.domain.tag.TagCatalog;
import com.uxplima.chat.domain.tag.TagId;
import com.uxplima.chat.domain.tag.TagPrice;
import com.uxplima.chat.domain.tag.TagProfile;
import com.uxplima.chat.domain.tag.TagState;
import com.uxplima.chat.domain.tag.Worn;
import com.uxplima.uxmlib.text.Text;

public final class Tags {

    public static final String STAFF = Permissions.STAFF_TAGS;
    public static final String MAKE = Permissions.TAG_MAKE;

    public record Settings(boolean approval, int maxLength, int perPlayer, TagId category) {}

    private final TagDirectory directory;
    private final TagProfileStore profiles;
    private final TagPurchases purchases;
    private final Screen screen;
    private final StaffNotifier staff;
    private final Supplier<Settings> settings;
    private final ChoiceMoments moments;
    private final Set<UUID> buying = ConcurrentHashMap.newKeySet();

    @SuppressWarnings("TooManyParameters")
    public Tags(
            TagDirectory directory,
            TagProfileStore profiles,
            TagPurchases purchases,
            Screen screen,
            StaffNotifier staff,
            Supplier<Settings> settings,
            ChoiceMoments moments) {
        this.directory = Objects.requireNonNull(directory, "directory");
        this.profiles = Objects.requireNonNull(profiles, "profiles");
        this.purchases = Objects.requireNonNull(purchases, "purchases");
        this.screen = Objects.requireNonNull(screen, "screen");
        this.staff = Objects.requireNonNull(staff, "staff");
        this.settings = Objects.requireNonNull(settings, "settings");
        this.moments = Objects.requireNonNull(moments, "moments");
    }

    public boolean holds(Chatter player, Tag tag) {
        if (tag.author().isPresent()) {
            return tag.author().get().equals(player.id()) && tag.state() == TagState.APPROVED;
        }
        if (tag.state() != TagState.APPROVED) {
            return false;
        }
        if (tag.permission().isBlank() && tag.price().isEmpty() && tag.groups().isEmpty()) {
            return true;
        }
        if (!tag.permission().isBlank() && player.hasPermission(tag.permission())) {
            return true;
        }
        if (tag.groups().stream().anyMatch(group -> player.groups().contains(group))) {
            return true;
        }
        return profiles.profileOf(player.id()).owned().contains(tag.id());
    }

    public boolean shows(Chatter player, Tag tag) {
        if (tag.author().isPresent()) {
            return tag.author().get().equals(player.id()) && tag.state() != TagState.DENIED;
        }
        return tag.state() == TagState.APPROVED && (!tag.hideWhenLocked() || holds(player, tag));
    }

    public List<Tag> shelf(Chatter player, TagId category) {
        TagProfile profile = profiles.profileOf(player.id());
        return catalog().inCategory(category).stream()
                .filter(tag -> shows(player, tag))
                .sorted(Comparator.comparing((Tag tag) -> !profile.favourites().contains(tag.id())))
                .toList();
    }

    public Reply wear(Chatter player, String written, Optional<String> variantId) {
        Optional<Tag> found = find(written);
        if (found.isEmpty()) {
            return Reply.of(CosmeticKeys.TAG_UNKNOWN, Text.placeholder("input", written));
        }
        Tag tag = found.get();
        if (!holds(player, tag)) {
            return Reply.of(CosmeticKeys.TAG_LOCKED, new Worded("tag", tag.display()));
        }
        if (variantId.isPresent()) {
            boolean held = tag.variant(variantId.get())
                    .filter(variant -> variant.permission().isBlank() || player.hasPermission(variant.permission()))
                    .isPresent();
            if (!held) {
                return Reply.of(CosmeticKeys.TAG_VARIANT_LOCKED, new Worded("tag", tag.display()));
            }
        }
        profiles.saveProfile(
                player.id(), profiles.profileOf(player.id()).wearing(Optional.of(new Worn(tag.id(), variantId))));
        moments.fire(player, Moment.TAG_SET, List.of(new Worded("tag", sourceOf(tag, variantId))));
        return Reply.silent();
    }

    public Reply clear(Chatter player) {
        profiles.saveProfile(player.id(), profiles.profileOf(player.id()).wearing(Optional.empty()));
        moments.fire(player, Moment.TAG_CLEARED, List.of());
        return Reply.silent();
    }

    public void lapse(Chatter player) {
        Optional<Worn> worn = profiles.profileOf(player.id()).worn();
        if (worn.isEmpty()) {
            return;
        }
        TagCatalog catalog = catalog();
        if (catalog.tags().isEmpty()) {
            return;
        }
        Optional<Tag> tag = catalog.byId(worn.get().tag());
        if (tag.isPresent() && holds(player, tag.get())) {
            return;
        }
        profiles.saveProfile(player.id(), profiles.profileOf(player.id()).wearing(Optional.empty()));
        moments.fire(
                player,
                Moment.TAG_LAPSED,
                List.of(new Worded(
                        "tag", tag.map(Tag::display).orElse(worn.get().tag().value()))));
    }

    public Reply favourite(Chatter player, String written) {
        Optional<Tag> found = find(written);
        if (found.isEmpty()) {
            return Reply.of(CosmeticKeys.TAG_UNKNOWN, Text.placeholder("input", written));
        }
        TagProfile next =
                profiles.profileOf(player.id()).flipFavourite(found.get().id());
        profiles.saveProfile(player.id(), next);
        return Reply.of(
                next.favourites().contains(found.get().id())
                        ? CosmeticKeys.TAG_FAVOURITE
                        : CosmeticKeys.TAG_UNFAVOURITE,
                new Worded("tag", found.get().display()));
    }

    public Reply buy(Chatter player, String written) {
        if (!buying.add(player.id())) {
            return Reply.of(CosmeticKeys.TAG_BUYING);
        }
        try {
            return buyOnce(player, written);
        } finally {
            buying.remove(player.id());
        }
    }

    private Reply buyOnce(Chatter player, String written) {
        Optional<Tag> found = find(written);
        if (found.isEmpty()) {
            return Reply.of(CosmeticKeys.TAG_UNKNOWN, Text.placeholder("input", written));
        }
        Tag tag = found.get();
        if (holds(player, tag)) {
            return Reply.of(CosmeticKeys.TAG_ALREADY, new Worded("tag", tag.display()));
        }
        if (tag.price().isEmpty()
                || tag.state() != TagState.APPROVED
                || tag.author().isPresent()) {
            return Reply.of(CosmeticKeys.TAG_NOT_FOR_SALE, new Worded("tag", tag.display()));
        }
        TagPrice price = tag.price().get();
        return switch (purchases.buy(player, price)) {
            case PAID -> {
                profiles.saveProfile(
                        player.id(), profiles.profileOf(player.id()).owning(tag.id()));
                yield Reply.of(
                        CosmeticKeys.TAG_BOUGHT,
                        new Worded("tag", tag.display()),
                        new Worded("price", purchases.describe(price)));
            }
            case CONDITIONS -> Reply.of(CosmeticKeys.TAG_CONDITIONS, new Worded("tag", tag.display()));
            case TOO_POOR -> Reply.of(CosmeticKeys.TAG_TOO_POOR, new Worded("price", purchases.describe(price)));
            case NO_CURRENCY -> Reply.of(CosmeticKeys.TAG_NO_CURRENCY);
        };
    }

    public Reply grant(UUID player, String playerName, String written, boolean give) {
        Optional<Tag> found = find(written);
        if (found.isEmpty()) {
            return Reply.of(CosmeticKeys.TAG_UNKNOWN, Text.placeholder("input", written));
        }
        TagProfile profile = profiles.profileOf(player);
        profiles.saveProfile(
                player,
                give
                        ? profile.owning(found.get().id())
                        : profile.losing(found.get().id()));
        return Reply.of(
                give ? CosmeticKeys.TAG_GIVEN : CosmeticKeys.TAG_TAKEN,
                Text.placeholder("player", playerName),
                new Worded("tag", found.get().display()));
    }

    public Reply make(Chatter player, String raw) {
        Settings current = settings.get();
        String plain = ColourCodes.strip(raw);
        if (plain.isBlank() || plain.codePointCount(0, plain.length()) > current.maxLength()) {
            return Reply.of(
                    CosmeticKeys.TAG_MADE_TOO_LONG, Text.placeholder("max", Integer.toString(current.maxLength())));
        }
        long made = catalog().tags().values().stream()
                .filter(tag -> tag.author().filter(player.id()::equals).isPresent())
                .count();
        if (made >= current.perPlayer()) {
            return Reply.of(
                    CosmeticKeys.TAG_MADE_LIMIT, Text.placeholder("max", Integer.toString(current.perPlayer())));
        }
        ChatService.Screened screened = screen.apply(player, plain, "tag");
        if (screened.refusal().isPresent()) {
            return screened.refusal().get();
        }
        if (!screened.text().equals(plain)) {
            return Reply.of(CosmeticKeys.TAG_MADE_FILTERED);
        }
        String id = ("p-" + player.name() + "-" + (made + 1)).toLowerCase(java.util.Locale.ROOT);
        if (!TagId.valid(id) || catalog().byId(TagId.of(id)).isPresent()) {
            return Reply.of(CosmeticKeys.TAG_MADE_TAKEN, Text.placeholder("input", id));
        }
        String source = ColourCodes.source(raw, ChatService.allowedCodes(player));
        Tag tag = Tag.playerMade(TagId.of(id), current.category(), source, player.id(), current.approval());
        directory.save(tag);
        if (tag.state() == TagState.PENDING) {
            staff.notify(STAFF, CosmeticKeys.STAFF_TAG_PENDING, Map.of("player", player.name(), "id", id));
            return Reply.of(CosmeticKeys.TAG_MADE_PENDING, Text.parsed("tag", source));
        }
        return Reply.of(CosmeticKeys.TAG_MADE, Text.parsed("tag", source));
    }

    public Reply review(String written, boolean approve) {
        Optional<Tag> found = find(written).filter(tag -> tag.state() == TagState.PENDING);
        if (found.isEmpty()) {
            return Reply.of(CosmeticKeys.TAG_UNKNOWN, Text.placeholder("input", written));
        }
        directory.save(found.get().withState(approve ? TagState.APPROVED : TagState.DENIED));
        return Reply.of(
                approve ? CosmeticKeys.TAG_APPROVED : CosmeticKeys.TAG_DENIED,
                new Worded("tag", found.get().display()));
    }

    public List<Tag> pending() {
        return catalog().tags().values().stream()
                .filter(tag -> tag.state() == TagState.PENDING)
                .toList();
    }

    public Optional<String> shown(Chatter player, long millis) {
        TagCatalog catalog = catalog();
        Optional<Worn> worn = profiles.profileOf(player.id()).worn();
        if (worn.isPresent()) {
            Optional<Tag> tag = catalog.byId(worn.get().tag()).filter(held -> holds(player, held));
            if (tag.isPresent()) {
                Optional<String> variant = worn.get().variant();
                return Optional.of(
                        variant.isPresent()
                                ? sourceOf(tag.get(), variant)
                                : tag.get().frameAt(millis));
            }
        }
        return catalog.tags().values().stream()
                .filter(tag -> tag.rankPriority().isPresent() && holds(player, tag))
                .max(Comparator.comparingInt(tag -> tag.rankPriority().getAsInt()))
                .map(tag -> tag.frameAt(millis));
    }

    public Optional<TagId> worn(Chatter player) {
        return profiles.profileOf(player.id()).worn().map(Worn::tag);
    }

    public boolean pinned(Chatter player, TagId tag) {
        return profiles.profileOf(player.id()).favourites().contains(tag);
    }

    public TagCatalog catalog() {
        return directory.current();
    }

    private Optional<Tag> find(String written) {
        if (!TagId.valid(written)) {
            return Optional.empty();
        }
        return catalog().byId(TagId.of(written));
    }

    private static String sourceOf(Tag tag, Optional<String> variantId) {
        return variantId.flatMap(tag::variant).map(variant -> variant.display()).orElse(tag.display());
    }
}
