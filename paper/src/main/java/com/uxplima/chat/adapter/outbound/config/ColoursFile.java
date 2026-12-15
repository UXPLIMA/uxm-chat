package com.uxplima.chat.adapter.outbound.config;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import com.uxplima.chat.application.Permissions;
import com.uxplima.chat.domain.colour.ColourCatalog;
import com.uxplima.chat.domain.colour.ColourIcons;
import com.uxplima.chat.domain.colour.ColourPattern;
import com.uxplima.chat.domain.colour.ColourPreset;
import com.uxplima.uxmlib.config.HoconConfig;
import org.spongepowered.configurate.ConfigurationNode;

public final class ColoursFile {

    public record Read(ColourCatalog catalog, List<String> problems) {}

    private ColoursFile() {}

    public static Read read(HoconConfig config) {
        List<String> problems = new ArrayList<>();
        Map<String, String> named = new LinkedHashMap<>();
        config.nodeAt("named").childrenMap().forEach((name, node) -> {
            String hex = node.getString("");
            if (ColourPreset.isHex(hex)) {
                named.put(String.valueOf(name).toLowerCase(Locale.ROOT), hex.toLowerCase(Locale.ROOT));
            } else {
                problems.add("colours.conf: the named colour " + name + " is not #rrggbb");
            }
        });
        Map<String, ColourPreset> presets = new LinkedHashMap<>();
        int position = 0;
        for (Map.Entry<Object, ? extends ConfigurationNode> entry :
                config.nodeAt("presets").childrenMap().entrySet()) {
            String id = String.valueOf(entry.getKey()).toLowerCase(Locale.ROOT);
            ConfigurationNode node = entry.getValue();
            try {
                List<String> colours = Nodes.texts(node, "colours");
                String icon = Nodes.text(node, "icon", "");
                presets.put(
                        id,
                        new ColourPreset(
                                id,
                                Nodes.text(node, "display", id),
                                icon.isBlank() ? ColourIcons.nearest(colours, named::get) : icon,
                                Nodes.number(node, "order", position++),
                                Nodes.text(node, "permission", Permissions.colourPreset(id)),
                                ColourPattern.valueOf(
                                        Nodes.text(node, "pattern", "solid").toUpperCase(Locale.ROOT)),
                                colours));
            } catch (IllegalArgumentException broken) {
                problems.add("colours.conf: the preset " + id + " is skipped: " + broken.getMessage());
            }
        }
        Map<String, String> groups = new LinkedHashMap<>();
        config.nodeAt("group-defaults")
                .childrenMap()
                .forEach((group, node) ->
                        groups.put(String.valueOf(group).toLowerCase(Locale.ROOT), node.getString("")));
        return new Read(new ColourCatalog(presets, named, groups), problems);
    }
}
