package com.uxplima.chat.application.cosmetic;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.UUID;

import com.uxplima.chat.application.Reply;
import com.uxplima.chat.application.port.Chatter;
import com.uxplima.chat.application.port.ChoiceMoments;
import com.uxplima.chat.application.port.ColourStore;
import com.uxplima.chat.application.port.StaffNotifier;
import com.uxplima.chat.application.port.TagProfileStore;
import com.uxplima.chat.application.port.TagPurchases;
import com.uxplima.chat.application.port.TagStore;
import com.uxplima.chat.application.text.Worded;
import com.uxplima.chat.domain.colour.ColourCatalog;
import com.uxplima.chat.domain.colour.ColourChoice;
import com.uxplima.chat.domain.colour.ColourPattern;
import com.uxplima.chat.domain.colour.ColourPreset;
import com.uxplima.chat.domain.tag.Tag;
import com.uxplima.chat.domain.tag.TagCatalog;
import com.uxplima.chat.domain.tag.TagId;
import com.uxplima.chat.domain.tag.TagProfile;
import com.uxplima.chat.domain.tag.TagState;
import com.uxplima.chat.domain.tag.Worn;
import org.junit.jupiter.api.Test;

class ChoiceMomentsTest {

    private static final UUID ALEX = UUID.fromString("00000000-0000-0000-0000-00000000000a");

    private final List<String> fired = new ArrayList<>();

    private final ChoiceMoments moments = (player, moment, values) -> fired.add(moment
            + values.stream()
                    .filter(Worded.class::isInstance)
                    .map(value -> " " + ((Worded) value).text())
                    .reduce("", String::concat));

    private final Map<UUID, TagProfile> profiles = new HashMap<>();
    private final TagProfileStore profileStore = new TagProfileStore() {
        @Override
        public TagProfile profileOf(UUID player) {
            return profiles.getOrDefault(player, TagProfile.empty());
        }

        @Override
        public void saveProfile(UUID player, TagProfile profile) {
            profiles.put(player, profile);
        }
    };

    private final Map<UUID, ColourChoice> choices = new HashMap<>();
    private final ColourStore colourStore = new ColourStore() {
        @Override
        public ColourChoice choiceOf(UUID player) {
            return choices.getOrDefault(player, ColourChoice.none());
        }

        @Override
        public void saveChoice(UUID player, ColourChoice choice) {
            choices.put(player, choice);
        }
    };

    @SuppressWarnings("unchecked")
    private static <T> T fake(Class<T> type) {
        return (T) Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[] {type}, (proxy, method, args) -> {
            throw new UnsupportedOperationException(method.getName());
        });
    }

    private static Chatter alexHolding(Set<String> permissions) {
        return (Chatter) Proxy.newProxyInstance(
                Chatter.class.getClassLoader(),
                new Class<?>[] {Chatter.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "id" -> ALEX;
                    case "name" -> "Alex";
                    case "hasPermission" -> permissions.contains((String) args[0]);
                    case "groups" -> List.of();
                    default -> throw new UnsupportedOperationException(method.getName());
                });
    }

    private static Tag tag(String id, String display) {
        return new Tag(
                TagId.of(id),
                TagId.of("general"),
                display,
                List.of(),
                0,
                "NAME_TAG",
                0,
                "uxmchat.tag." + id,
                List.of(),
                OptionalInt.empty(),
                false,
                "",
                List.of(),
                Optional.empty(),
                Optional.empty(),
                TagState.APPROVED);
    }

    private Tags tags(Tag... shipped) {
        List<Tag> stored = new ArrayList<>(List.of(shipped));
        TagStore store = new TagStore() {
            @Override
            public List<Tag> all() {
                return List.copyOf(stored);
            }

            @Override
            public void save(Tag tag) {
                stored.add(tag);
            }

            @Override
            public void delete(TagId id) {
                stored.removeIf(tag -> tag.id().equals(id));
            }
        };
        TagDirectory directory =
                new TagDirectory(store, () -> new TagDirectory.FileParts(TagCatalog.empty(), List.of()), () -> {});
        directory.reload();
        return new Tags(
                directory,
                profileStore,
                fake(TagPurchases.class),
                (speaker, text, where) -> {
                    throw new UnsupportedOperationException("screen");
                },
                fake(StaffNotifier.class),
                () -> new Tags.Settings(false, 16, 1, TagId.of("player")),
                moments);
    }

    @Test
    void wearingATagRunsTheSetListWithTheTagAndSaysNothingElse() {
        Tags tags = tags(tag("vip", "@custom.tag.vip"));

        Reply reply = tags.wear(alexHolding(Set.of("uxmchat.tag.vip")), "vip", Optional.empty());

        assertThat(reply.isSilent()).isTrue();
        assertThat(fired).containsExactly("TAG_SET @custom.tag.vip");
    }

    @Test
    void aTagThePlayerNoLongerHoldsComesOffAtJoinAndRunsTheLapsedList() {
        Tags tags = tags(tag("vip", "<gold>[VIP]"), tag("mvp", "<aqua>[MVP]"));
        profiles.put(ALEX, TagProfile.empty().wearing(Optional.of(new Worn(TagId.of("vip"), Optional.empty()))));

        tags.lapse(alexHolding(Set.of("uxmchat.tag.vip")));
        assertThat(fired).as("a tag still held stays on").isEmpty();

        tags.lapse(alexHolding(Set.of()));
        assertThat(profiles.get(ALEX).worn()).isEmpty();
        assertThat(fired).containsExactly("TAG_LAPSED <gold>[VIP]");
    }

    @Test
    void aTagWrittenWithAnEmptyPermissionIsEveryPlayersAndShowsAsTheirRankTag() {
        Tag member = new Tag(
                TagId.of("member"),
                TagId.of("ranks"),
                "@custom.tag.member",
                List.of(),
                0,
                "STONE",
                0,
                "",
                List.of(),
                OptionalInt.of(1),
                false,
                "",
                List.of(),
                Optional.empty(),
                Optional.empty(),
                TagState.APPROVED);
        Tags tags = tags(member, tag("vip", "<gold>[VIP]"));

        assertThat(tags.shown(alexHolding(Set.of()), 0)).contains("@custom.tag.member");
        assertThat(tags.holds(
                        alexHolding(Set.of()),
                        tags.catalog().byId(TagId.of("vip")).orElseThrow()))
                .as("a tag with its own permission still needs it")
                .isFalse();
    }

    @Test
    void aTagIsNotTakenOffWhileTheTagsHaveNotLoaded() {
        Tags tags = tags();
        profiles.put(ALEX, TagProfile.empty().wearing(Optional.of(new Worn(TagId.of("vip"), Optional.empty()))));

        tags.lapse(alexHolding(Set.of()));

        assertThat(profiles.get(ALEX).worn()).isPresent();
        assertThat(fired).isEmpty();
    }

    @Test
    void aColourThePlayerMayNoLongerUseComesOffAtJoinAndRunsTheLapsedList() {
        ColourPreset sky = new ColourPreset(
                "sky",
                "Sky",
                "LIGHT_BLUE_DYE",
                0,
                "uxmchat.colour.preset.sky",
                ColourPattern.SOLID,
                List.of("#48CAE4"));
        Colours colours =
                new Colours(() -> new ColourCatalog(Map.of("sky", sky), Map.of(), Map.of()), colourStore, moments);
        choices.put(ALEX, ColourChoice.none().withPreset("sky"));

        colours.lapse(alexHolding(Set.of("uxmchat.colour.preset.sky")));
        assertThat(fired).as("a colour still allowed stays").isEmpty();

        colours.lapse(alexHolding(Set.of()));
        assertThat(choices.get(ALEX).preset()).isEmpty();
        assertThat(fired).containsExactly("COLOUR_LAPSED");
    }
}
