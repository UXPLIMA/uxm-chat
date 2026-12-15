package com.uxplima.chat.application.cosmetic;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;

import com.uxplima.chat.application.Permissions;
import com.uxplima.chat.application.Reply;
import com.uxplima.chat.application.chat.LineRenderer;
import com.uxplima.chat.application.message.CosmeticKeys;
import com.uxplima.chat.application.port.Chatter;
import com.uxplima.chat.application.port.ChoiceMoments;
import com.uxplima.chat.application.port.ChoiceMoments.Moment;
import com.uxplima.chat.application.port.ColourStore;
import com.uxplima.chat.application.text.Body;
import com.uxplima.chat.application.text.Escapes;
import com.uxplima.chat.application.text.LetterColours;
import com.uxplima.chat.domain.colour.ColourCatalog;
import com.uxplima.chat.domain.colour.ColourChoice;
import com.uxplima.chat.domain.colour.ColourPreset;
import com.uxplima.chat.domain.colour.Modifier;
import com.uxplima.uxmlib.text.Text;

public final class Colours {

    public static final String HEX = Permissions.COLOUR_HEX;
    public static final String NAMED = Permissions.COLOUR_NAMED;

    private final Supplier<ColourCatalog> catalog;
    private final ColourStore store;
    private final ChoiceMoments moments;

    public Colours(Supplier<ColourCatalog> catalog, ColourStore store, ChoiceMoments moments) {
        this.catalog = Objects.requireNonNull(catalog, "catalog");
        this.store = Objects.requireNonNull(store, "store");
        this.moments = Objects.requireNonNull(moments, "moments");
    }

    public Reply choose(Chatter player, String written) {
        String input = written.strip();
        ColourChoice current = store.choiceOf(player.id());
        if (ColourPreset.isHex(input)) {
            if (!player.hasPermission(HEX)) {
                return Reply.of(CosmeticKeys.COLOUR_LOCKED, Text.placeholder("input", input));
            }
            return save(player, current.withHex(input.toLowerCase(Locale.ROOT)));
        }
        String id = input.toLowerCase(Locale.ROOT);
        Optional<ColourPreset> preset = catalog.get().byId(id);
        if (preset.isPresent()) {
            if (!may(player, preset.get())) {
                return Reply.of(CosmeticKeys.COLOUR_LOCKED, Text.placeholder("input", input));
            }
            return save(player, current.withPreset(id));
        }
        String named = catalog.get().named().get(id);
        if (named != null) {
            if (!player.hasPermission(NAMED) && !player.hasPermission(NAMED + "." + id)) {
                return Reply.of(CosmeticKeys.COLOUR_LOCKED, Text.placeholder("input", input));
            }
            return save(player, current.withHex(named));
        }
        return Reply.of(CosmeticKeys.COLOUR_UNKNOWN, Text.placeholder("input", input));
    }

    public Reply flip(Chatter player, Modifier modifier) {
        if (!player.hasPermission(permission(modifier))) {
            return Reply.of(CosmeticKeys.COLOUR_LOCKED, Text.placeholder("input", modifier.tag()));
        }
        ColourChoice next = store.choiceOf(player.id()).flip(modifier);
        store.saveChoice(player.id(), next);
        return Reply.of(
                next.modifiers().contains(modifier)
                        ? CosmeticKeys.COLOUR_MODIFIER_ON
                        : CosmeticKeys.COLOUR_MODIFIER_OFF,
                Text.placeholder("modifier", modifier.tag()));
    }

    public Reply clear(Chatter player) {
        store.saveChoice(player.id(), ColourChoice.none());
        moments.fire(player, Moment.COLOUR_CLEARED, List.of());
        return Reply.silent();
    }

    public void lapse(Chatter player) {
        ColourChoice choice = store.choiceOf(player.id());
        ColourChoice kept = choice;
        if (choice.preset().isPresent()) {
            Optional<ColourPreset> preset = catalog.get().byId(choice.preset().get());
            if (preset.isEmpty() || !may(player, preset.get())) {
                kept = kept.withoutColour();
            }
        } else if (choice.hex().isPresent() && !player.hasPermission(HEX) && !player.hasPermission(NAMED)) {
            kept = kept.withoutColour();
        }
        for (Modifier modifier : choice.modifiers()) {
            if (!mayStyle(player, modifier)) {
                kept = kept.flip(modifier);
            }
        }
        if (kept.equals(choice)) {
            return;
        }
        store.saveChoice(player.id(), kept);
        moments.fire(player, Moment.COLOUR_LAPSED, List.of());
    }

    public List<ColourPreset> available(Chatter player) {
        return catalog.get().sorted().stream()
                .filter(preset -> may(player, preset))
                .toList();
    }

    public List<ColourPreset> all() {
        return catalog.get().sorted();
    }

    public static boolean mayStyle(Chatter player, Modifier modifier) {
        return player.hasPermission(permission(modifier));
    }

    public ColourChoice choiceOf(Chatter player) {
        return store.choiceOf(player.id());
    }

    public Body paint(Chatter player, Body body) {
        ColourChoice choice = store.choiceOf(player.id());
        String open = "";
        String close = "";
        if (choice.hex().isPresent()) {
            open = "<" + choice.hex().get() + ">";
            close = "</" + choice.hex().get() + ">";
        } else {
            Optional<ColourPreset> preset = choice.preset()
                    .flatMap(id -> catalog.get().byId(id))
                    .filter(found -> may(player, found))
                    .or(() -> catalog.get().defaultFor(player.groups()));
            if (preset.isPresent()) {
                String[] tags = tags(preset.get());
                open = tags[0];
                close = tags[1];
            }
        }
        for (Modifier modifier : choice.modifiers()) {
            if (player.hasPermission(permission(modifier))) {
                open = open + "<" + modifier.tag() + ">";
                close = "</" + modifier.tag() + ">" + close;
            }
        }
        if (open.isEmpty()) {
            return body;
        }
        return body.styled(open, close).with(LetterColours.resolver());
    }

    public static String sample(ColourPreset preset, String text) {
        String[] tags = tags(preset);
        return tags[0] + text + tags[1];
    }

    private static String[] tags(ColourPreset preset) {
        String colours = String.join(":", preset.colours());
        return switch (preset.pattern()) {
            case SOLID ->
                new String[] {
                    "<" + preset.colours().getFirst() + ">",
                    "</" + preset.colours().getFirst() + ">"
                };
            case GRADIENT -> new String[] {"<gradient:" + colours + ">", "</gradient>"};
            case RAINBOW -> new String[] {"<rainbow>", "</rainbow>"};
            case SEQUENCE ->
                new String[] {"<" + LetterColours.NAME + ":sequence:" + colours + ">", "</" + LetterColours.NAME + ">"};
            case RANDOM ->
                new String[] {"<" + LetterColours.NAME + ":random:" + colours + ">", "</" + LetterColours.NAME + ">"};
        };
    }

    public static boolean may(Chatter player, ColourPreset preset) {
        return preset.permission().isBlank() || player.hasPermission(preset.permission());
    }

    private static String permission(Modifier modifier) {
        return Permissions.colourStyle(modifier.tag());
    }

    private Reply save(Chatter player, ColourChoice next) {
        store.saveChoice(player.id(), next);
        Body sample = paint(player, new Body(Escapes.escape(player.name()), List.of(), player.name()));
        moments.fire(
                player,
                Moment.COLOUR_SET,
                List.of(Text.component(
                        "sample", LineRenderer.draw(sample.source(), sample.resolvers(), LineRenderer.JAVA))));
        return Reply.silent();
    }
}
