package com.uxplima.chat.adapter.inbound.gui;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.function.BiFunction;
import java.util.function.Function;

import org.bukkit.Material;
import org.bukkit.entity.Player;

import net.kyori.adventure.text.Component;

import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import com.google.gson.JsonPrimitive;
import com.uxplima.chat.application.Permissions;
import com.uxplima.chat.application.message.EditorKeys;
import com.uxplima.chat.application.message.MenuKeys;
import com.uxplima.uxmlib.gui.CatalogueWords;
import com.uxplima.uxmlib.gui.input.InputRequest;
import com.uxplima.uxmlib.gui.style.Lore;
import com.uxplima.uxmlib.menu.EditorSpec;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.property.CatalogTextPrompt;
import com.uxplima.uxmlib.menu.property.EditableProperty;
import com.uxplima.uxmlib.menu.property.ListProperty;
import com.uxplima.uxmlib.menu.property.ListPropertyText;
import com.uxplima.uxmlib.menu.property.NumberProperty;
import com.uxplima.uxmlib.menu.property.TextProperty;
import com.uxplima.uxmlib.menu.property.ToggleProperty;
import com.uxplima.uxmlib.menu.runtime.MenuActionContext;
import com.uxplima.uxmlib.menu.runtime.MenuContext;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.text.Text;
import com.uxplima.uxmlib.text.message.Messages;
import com.uxplima.uxmlib.text.style.Styler;

public final class ChatEditors {

    public static final String MENU = "editor";

    private static final String INPUT_KEY = "chat.editor";

    public static final String ACTIONS_PERMISSION = Permissions.EDITOR_ACTIONS;

    public enum Type {
        TEXT,
        NUMBER,
        FLAG,
        CHOICE,
        LINES
    }

    public record Field(
            String path,
            Type type,
            EditorKeys label,
            Material icon,
            List<String> choices,
            Optional<Function<String, List<String>>> read,
            Optional<BiFunction<String, List<String>, String>> write,
            boolean actions) {

        public Field {
            choices = List.copyOf(choices);
        }

        public static Field of(String path, Type type, EditorKeys label, Material icon) {
            return new Field(path, type, label, icon, List.of(), Optional.empty(), Optional.empty(), false);
        }

        public static Field actions(String path, EditorKeys label, Material icon) {
            return new Field(path, Type.LINES, label, icon, List.of(), Optional.empty(), Optional.empty(), true);
        }

        public static Field choice(String path, EditorKeys label, Material icon, List<String> choices) {
            return new Field(path, Type.CHOICE, label, icon, choices, Optional.empty(), Optional.empty(), false);
        }
    }

    public interface Kind {

        String name();

        EditorKeys title();

        String permission();

        List<String> ids();

        Optional<String> json(String id);

        String display(String id);

        default boolean interfaceWords() {
            return false;
        }

        String icon(String id);

        void save(String id, String json);

        void delete(String id);

        boolean valid(String id);

        List<Field> fields();
    }

    public record View(Kind kind, List<String> ids) {

        public View {
            ids = List.copyOf(ids);
        }
    }

    public record Row(Kind kind, String id) {}

    private final Windows windows;
    private final Menus menus;
    private final Messages messages;
    private final Styler styler;
    private final CatalogueWords words;
    private final CatalogTextPrompt prompt;
    private final Path folder;
    private final Scheduler scheduler;

    @SuppressWarnings("TooManyParameters")
    public ChatEditors(
            MenuBindings bindings,
            Windows windows,
            Menus menus,
            Messages messages,
            Styler styler,
            CatalogueWords words,
            CatalogTextPrompt prompt,
            Path folder,
            Scheduler scheduler) {
        this.windows = Objects.requireNonNull(windows, "windows");
        this.menus = Objects.requireNonNull(menus, "menus");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.styler = Objects.requireNonNull(styler, "styler");
        this.words = Objects.requireNonNull(words, "words");
        this.prompt = Objects.requireNonNull(prompt, "prompt");
        this.folder = Objects.requireNonNull(folder, "folder");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        Objects.requireNonNull(bindings, "bindings");
        bindings.list("chat:editor-list", context -> {
            View view = context.subject(View.class);
            return view.ids().stream().map(id -> new Row(view.kind(), id)).toList();
        });
        bindings.condition(
                "chat:editor-none",
                (context, args) -> context.subject(View.class).ids().isEmpty());
        bindings.action("chat:editor-open", context -> {
            Row row = context.context().entry(Row.class);
            openObject(context.player(), row.kind(), row.id());
        });
        bindings.action("chat:editor-new", this::askForNew);
        bindings.placeholder("editor_icon", context -> {
            Row row = context.entry(Row.class);
            return row.kind().icon(row.id());
        });
        bindings.placeholder("tile_editor", this::tile);
    }

    public void open(Player player, Kind kind) {
        if (!player.hasPermission(kind.permission())) {
            messages.send(player, MenuKeys.NOT_ALLOWED);
            return;
        }
        windows.open(player, MENU, new View(kind, kind.ids()));
    }

    private void openObject(Player player, Kind kind, String id) {
        if (!player.hasPermission(kind.permission())) {
            messages.send(player, MenuKeys.NOT_ALLOWED);
            return;
        }
        EditorSpec spec = EditorSpec.builder()
                .layout(EditorLayouts.properties(folder))
                .title((viewer, subject) ->
                        Component.text(Text.plain(Text.mini(messages.expandLine(viewer, kind.display(id))))))
                .valueLore(EditorKeys.VALUE.defaultTemplate())
                .blocks(
                        EditorKeys.CRUMB.path(),
                        MenuKeys.LORE_DESCRIPTION.path(),
                        EditorKeys.DESCRIPTION.path(),
                        MenuKeys.LORE_DETAILS.path(),
                        EditorKeys.ACTION.path())
                .backName(MenuKeys.BUTTON_BACK.path())
                .properties(subject -> properties(player, kind, id))
                .onBack(viewer -> open(viewer, kind))
                .onDelete(
                        EditorKeys.DELETE.path(),
                        EditorKeys.DELETE_CONFIRM.path(),
                        (viewer, subject) -> delete(viewer, kind, id))
                .build();
        menus.openEditor(player, spec, id);
    }

    private List<EditableProperty> properties(Player player, Kind kind, String id) {
        List<EditableProperty> out = new ArrayList<>();
        for (Field field : kind.fields()) {
            if (may(player, field)) {
                out.add(property(player, kind, id, field));
            }
        }
        return List.copyOf(out);
    }

    private EditableProperty property(Player player, Kind kind, String id, Field field) {
        return switch (field.type()) {
            case TEXT ->
                new TextProperty(
                        INPUT_KEY,
                        field.label().path(),
                        EditorKeys.TEXT_PROMPT.path(),
                        field.icon(),
                        () -> JsonPatch.text(body(kind, id), field.path()),
                        written -> Optional.of(written.strip()),
                        written -> patch(player, kind, id, field, new JsonPrimitive(written)),
                        prompt,
                        scheduler);
            case NUMBER ->
                new NumberProperty(
                        field.label().path(),
                        field.icon(),
                        () -> number(JsonPatch.text(body(kind, id), field.path())),
                        1,
                        10,
                        0,
                        1_000_000,
                        value -> patch(player, kind, id, field, new JsonPrimitive(value)),
                        scheduler);
            case FLAG ->
                new ToggleProperty<>(
                        field.label().path(),
                        field.icon(),
                        List.of(Boolean.FALSE, Boolean.TRUE),
                        () -> Boolean.parseBoolean(JsonPatch.text(body(kind, id), field.path())),
                        (viewer, on) -> Text.plain(messages.render(viewer, on ? EditorKeys.YES : EditorKeys.NO)),
                        on -> patch(player, kind, id, field, new JsonPrimitive(on)),
                        scheduler);
            case CHOICE ->
                new ToggleProperty<>(
                        field.label().path(),
                        field.icon(),
                        field.choices(),
                        () -> {
                            String now = JsonPatch.text(body(kind, id), field.path());
                            return field.choices().contains(now)
                                    ? now
                                    : field.choices().getFirst();
                        },
                        (viewer, choice) -> choice.toLowerCase(Locale.ROOT),
                        choice -> patch(player, kind, id, field, new JsonPrimitive(choice)),
                        scheduler);
            case LINES ->
                new ListProperty(
                        INPUT_KEY,
                        field.label().path(),
                        field.icon(),
                        words,
                        () -> styler.theme(),
                        () -> lines(kind, id, field),
                        written -> patchLines(player, kind, id, field, written),
                        listText(),
                        EditorLayouts.listSubMenu(folder),
                        prompt,
                        scheduler);
        };
    }

    private List<String> lines(Kind kind, String id, Field field) {
        String body = body(kind, id);
        if (field.read().isPresent()) {
            return field.read().get().apply(body);
        }
        return JsonPatch.get(body, field.path())
                .filter(JsonElement::isJsonArray)
                .map(array -> {
                    List<String> out = new ArrayList<>();
                    array.getAsJsonArray().forEach(element -> out.add(element.getAsString()));
                    return List.copyOf(out);
                })
                .orElse(List.of());
    }

    private static boolean may(Player player, Field field) {
        return !field.actions() || player.hasPermission(ACTIONS_PERMISSION);
    }

    private void patchLines(Player player, Kind kind, String id, Field field, List<String> written) {
        if (!may(player, field)) {
            messages.send(player, MenuKeys.NOT_ALLOWED);
            return;
        }
        if (field.write().isPresent()) {
            save(player, kind, id, field.write().get().apply(body(kind, id), List.copyOf(written)));
            return;
        }
        patch(player, kind, id, field, JsonPatch.tree(List.copyOf(written)));
    }

    private void patch(Player player, Kind kind, String id, Field field, JsonElement value) {
        if (!may(player, field)) {
            messages.send(player, MenuKeys.NOT_ALLOWED);
            return;
        }
        String body = body(kind, id);
        boolean blank = value.isJsonPrimitive()
                && value.getAsJsonPrimitive().isString()
                && value.getAsString().isBlank();
        save(player, kind, id, blank ? JsonPatch.remove(body, field.path()) : JsonPatch.set(body, field.path(), value));
    }

    private void save(Player player, Kind kind, String id, String json) {
        try {
            kind.save(id, json);
        } catch (IllegalArgumentException | JsonParseException refused) {
            messages.send(
                    player, EditorKeys.BAD_VALUE, Text.placeholder("reason", String.valueOf(refused.getMessage())));
        }
    }

    private String body(Kind kind, String id) {
        return kind.json(id).orElse("{}");
    }

    private void askForNew(MenuActionContext context) {
        Player player = context.player();
        Kind kind = context.context().subject(View.class).kind();
        prompt.prompt(
                player,
                InputRequest.of(INPUT_KEY, EditorKeys.NEW_PROMPT.path()),
                written -> create(player, kind, written.strip().toLowerCase(Locale.ROOT)),
                () -> open(player, kind));
    }

    private void create(Player player, Kind kind, String id) {
        if (!kind.valid(id)) {
            messages.send(player, EditorKeys.BAD_ID, Text.placeholder("input", id));
            return;
        }
        if (kind.json(id).isPresent()) {
            messages.send(player, EditorKeys.EXISTS, Text.placeholder("input", id));
            openObject(player, kind, id);
            return;
        }
        scheduler.async(() -> {
            try {
                kind.save(id, "{}");
            } catch (IllegalArgumentException refused) {
                messages.send(
                        player, EditorKeys.BAD_VALUE, Text.placeholder("reason", String.valueOf(refused.getMessage())));
                return;
            }
            messages.send(player, EditorKeys.CREATED, Text.placeholder("input", id));
            scheduler.entity(player, () -> openObject(player, kind, id));
        });
    }

    private void delete(Player player, Kind kind, String id) {
        scheduler.async(() -> {
            kind.delete(id);
            messages.send(player, EditorKeys.DELETED, Text.placeholder("input", id));
            scheduler.entity(player, () -> open(player, kind));
        });
    }

    private String tile(MenuContext context) {
        Player viewer = context.viewer();
        Row row = context.entry(Row.class);
        Component lore = Lore.of(styler.theme())
                .crumb(messages.render(viewer, EditorKeys.ROW_CRUMB))
                .details(messages.render(viewer, MenuKeys.LORE_DETAILS))
                .row(messages.render(viewer, EditorKeys.ID_LABEL), TileTitles.verbatim(row.id()))
                .action(messages.render(viewer, EditorKeys.ACTION_EDIT))
                .build();
        Component title = Text.mini(messages.expandLine(viewer, row.kind().display(row.id())));
        return TileTitles.serialize(TileTitles.titled(
                styler.theme(), context, row.kind().interfaceWords() ? title : TileTitles.verbatim(title), lore));
    }

    private static long number(String written) {
        try {
            return Math.round(Double.parseDouble(written));
        } catch (NumberFormatException notANumber) {
            return 0;
        }
    }

    private static ListPropertyText listText() {
        return new ListPropertyText(
                EditorKeys.LIST_TITLE.path(),
                EditorKeys.LIST_ENTRY.path(),
                EditorKeys.LIST_HINTS.path(),
                EditorKeys.LIST_ADD.path(),
                EditorKeys.LIST_ADD_PROMPT.path(),
                EditorKeys.LIST_EDIT_PROMPT.path(),
                EditorKeys.LIST_REMOVE_CONFIRM.path(),
                MenuKeys.BUTTON_BACK.path(),
                EditorKeys.LIST_EMPTY.path(),
                EditorKeys.ACTION_LIST.path());
    }
}
