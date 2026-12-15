package com.uxplima.chat.domain.command;

import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.regex.Pattern;

public record CustomCommand(
        String name,
        List<String> aliases,
        String description,
        String permission,
        int minArgs,
        int maxArgs,
        String usage,
        List<String> conditions,
        List<String> actions,
        List<String> denied,
        Duration cooldown) {

    private static final Pattern NAME = Pattern.compile("[a-z0-9_-]{1,32}");

    public CustomCommand {
        Objects.requireNonNull(name, "name");
        aliases = List.copyOf(aliases);
        Objects.requireNonNull(description, "description");
        Objects.requireNonNull(permission, "permission");
        Objects.requireNonNull(usage, "usage");
        conditions = List.copyOf(conditions);
        actions = List.copyOf(actions);
        denied = List.copyOf(denied);
        Objects.requireNonNull(cooldown, "cooldown");
        if (!NAME.matcher(name).matches()) {
            throw new IllegalArgumentException("a command name is 1 to 32 of a-z, 0-9, _ and -: " + name);
        }
        if (actions.isEmpty()) {
            throw new IllegalArgumentException("the command " + name + " has no action");
        }
        if (maxArgs >= 0 && maxArgs < minArgs) {
            throw new IllegalArgumentException("the command " + name + " allows fewer words than it needs");
        }
    }

    public boolean fits(int words) {
        return words >= minArgs && (maxArgs < 0 || words <= maxArgs);
    }
}
