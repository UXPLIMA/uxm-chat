package com.uxplima.chat.adapter.outbound.config;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import com.uxplima.chat.domain.command.CustomCommand;
import com.uxplima.uxmlib.config.HoconConfig;
import org.spongepowered.configurate.ConfigurationNode;

public final class CustomCommandsFile {

    public record Read(List<CustomCommand> commands, List<String> problems) {}

    private CustomCommandsFile() {}

    public static Read read(HoconConfig config) {
        List<CustomCommand> commands = new ArrayList<>();
        List<String> problems = new ArrayList<>();
        for (Map.Entry<Object, ? extends ConfigurationNode> entry :
                config.nodeAt("commands").childrenMap().entrySet()) {
            String name = String.valueOf(entry.getKey()).toLowerCase(Locale.ROOT);
            ConfigurationNode node = entry.getValue();
            if (!Nodes.flag(node, "enabled", true)) {
                continue;
            }
            try {
                commands.add(new CustomCommand(
                        name,
                        Nodes.texts(node, "aliases"),
                        Nodes.text(node, "description", ""),
                        Nodes.text(node, "permission", ""),
                        Nodes.number(node, "min-args", 0),
                        Nodes.number(node, "max-args", -1),
                        Nodes.text(node, "usage", ""),
                        Nodes.texts(node, "conditions"),
                        Nodes.texts(node, "actions"),
                        Nodes.texts(node, "denied"),
                        Duration.ofSeconds(Math.max(0, Nodes.number(node, "cooldown-seconds", 0)))));
            } catch (IllegalArgumentException broken) {
                problems.add("custom-commands.conf: " + broken.getMessage());
            }
        }
        return new Read(commands, problems);
    }
}
