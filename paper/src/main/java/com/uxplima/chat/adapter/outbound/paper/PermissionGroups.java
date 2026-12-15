package com.uxplima.chat.adapter.outbound.paper;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;

import com.uxplima.chat.application.port.Chatter;
import com.uxplima.chat.application.port.Meta;

public final class PermissionGroups implements Meta {

    private final Supplier<List<String>> known;

    public PermissionGroups(Supplier<List<String>> known) {
        this.known = Objects.requireNonNull(known, "known");
    }

    public List<String> groups(Chatter chatter) {
        return known.get().stream()
                .filter(group -> chatter.hasPermission("group." + group))
                .toList();
    }

    @Override
    public String prefix(Chatter chatter) {
        return "";
    }

    @Override
    public String suffix(Chatter chatter) {
        return "";
    }

    @Override
    public Optional<String> value(Chatter chatter, String key) {
        return Optional.empty();
    }
}
