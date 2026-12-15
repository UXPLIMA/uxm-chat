package com.uxplima.chat.adapter.inbound.gui;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.OptionalInt;

import org.bukkit.Material;

import com.uxplima.uxmlib.config.HoconConfig;
import com.uxplima.uxmlib.menu.EntityEditorLayout;
import com.uxplima.uxmlib.menu.property.ListPropertyLayout;

public final class EditorLayouts {

    public static final String PROPERTIES_FILE = "menus/editor-properties.conf";

    public static final String LIST_FILE = "menus/editor-list.conf";

    private EditorLayouts() {}

    public static EntityEditorLayout properties(Path dataFolder) {
        Objects.requireNonNull(dataFolder, "dataFolder");
        HoconConfig config = HoconConfig.load(dataFolder.resolve(PROPERTIES_FILE));
        int rows = Math.max(1, Math.min(6, config.getInt("rows", 6)));
        List<Integer> slots = within(slots(config.getList("property-slots", String.class)), rows);
        return new EntityEditorLayout(
                rows,
                slots.isEmpty() ? within(slots("10-16", "19-25", "28-34", "37-43"), rows) : slots,
                within(config.getInt("back-slot", 49), rows, 49),
                OptionalInt.of(within(config.getInt("delete-slot", 53), rows, 53)),
                material(config.getString("back-icon", ""), Material.FEATHER),
                material(config.getString("delete-icon", ""), Material.BARRIER),
                material(config.getString("filler", ""), Material.GRAY_STAINED_GLASS_PANE));
    }

    public static ListPropertyLayout listSubMenu(Path dataFolder) {
        Objects.requireNonNull(dataFolder, "dataFolder");
        HoconConfig config = HoconConfig.load(dataFolder.resolve(LIST_FILE));
        int rows = Math.max(1, Math.min(6, config.getInt("rows", 6)));
        List<Integer> slots = within(slots(config.getList("entry-slots", String.class)), rows);
        return new ListPropertyLayout(
                rows,
                slots.isEmpty() ? within(slots("10-16", "19-25", "28-34"), rows) : slots,
                within(config.getInt("add-slot", 53), rows, 53),
                within(config.getInt("back-slot", 45), rows, 45),
                material(config.getString("entry-icon", ""), Material.PAPER),
                material(config.getString("add-icon", ""), Material.LIME_DYE),
                material(config.getString("back-icon", ""), Material.FEATHER),
                material(config.getString("filler", ""), Material.GRAY_STAINED_GLASS_PANE));
    }

    private static List<Integer> within(List<Integer> slots, int rows) {
        int size = rows * 9;
        List<Integer> kept = new ArrayList<>(slots.size());
        for (int slot : slots) {
            if (slot >= 0 && slot < size) {
                kept.add(slot);
            }
        }
        return List.copyOf(kept);
    }

    private static int within(int slot, int rows, int fallback) {
        int size = rows * 9;
        return slot >= 0 && slot < size ? slot : Math.min(fallback, size - 1);
    }

    private static List<Integer> slots(String... tokens) {
        return slots(List.of(tokens));
    }

    private static List<Integer> slots(List<String> tokens) {
        List<Integer> found = new ArrayList<>();
        for (String token : tokens) {
            addToken(found, token.strip());
        }
        return List.copyOf(found);
    }

    private static void addToken(List<Integer> found, String token) {
        int dash = token.indexOf('-');
        try {
            if (dash < 0) {
                found.add(Integer.parseInt(token));
                return;
            }
            int from = Integer.parseInt(token.substring(0, dash).strip());
            int to = Integer.parseInt(token.substring(dash + 1).strip());
            for (int slot = from; slot <= to; slot++) {
                found.add(slot);
            }
        } catch (NumberFormatException notASlot) {
            // ignored
        }
    }

    private static Material material(String written, Material fallback) {
        Material found = Material.matchMaterial(written.trim().toUpperCase(Locale.ROOT));
        return found == null ? fallback : found;
    }
}
