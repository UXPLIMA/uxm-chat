package com.uxplima.chat.adapter.outbound.config;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import com.uxplima.chat.application.port.ChoiceMoments.Moment;
import com.uxplima.uxmlib.config.HoconConfig;
import org.spongepowered.configurate.ConfigurationNode;
import org.spongepowered.configurate.serialize.SerializationException;

public final class ChoiceEffectsFile {

    private static final Map<Moment, List<String>> SHIPPED = Map.of(
            Moment.TAG_SET, List.of("[message] @tag.worn", "[sound] entity.item.pickup 0.6 1.6"),
            Moment.TAG_CLEARED, List.of("[message] @tag.cleared", "[sound] entity.item_frame.remove_item 0.5 1.0"),
            Moment.TAG_LAPSED, List.of("[message] @tag.lapsed"),
            Moment.COLOUR_SET, List.of("[message] @colour.set", "[sound] block.amethyst_block.chime 0.6 1.4"),
            Moment.COLOUR_CLEARED, List.of("[message] @colour.cleared", "[sound] block.amethyst_block.break 0.5 0.9"),
            Moment.COLOUR_LAPSED, List.of("[message] @colour.lapsed"));

    private ChoiceEffectsFile() {}

    public static Map<Moment, List<String>> tags(HoconConfig file) {
        return read(file, Moment.TAG_SET, Moment.TAG_CLEARED, Moment.TAG_LAPSED);
    }

    public static Map<Moment, List<String>> colours(HoconConfig file) {
        return read(file, Moment.COLOUR_SET, Moment.COLOUR_CLEARED, Moment.COLOUR_LAPSED);
    }

    private static Map<Moment, List<String>> read(HoconConfig file, Moment set, Moment cleared, Moment lapsed) {
        Map<Moment, List<String>> lists = new EnumMap<>(Moment.class);
        lists.put(set, list(file.nodeAt("effects", "set"), set));
        lists.put(cleared, list(file.nodeAt("effects", "cleared"), cleared));
        lists.put(lapsed, list(file.nodeAt("effects", "lapsed"), lapsed));
        return Map.copyOf(lists);
    }

    private static List<String> list(ConfigurationNode node, Moment moment) {
        if (node.virtual()) {
            return SHIPPED.getOrDefault(moment, List.of());
        }
        try {
            return List.copyOf(node.getList(String.class, List.of()));
        } catch (SerializationException unreadable) {
            return SHIPPED.getOrDefault(moment, List.of());
        }
    }
}
