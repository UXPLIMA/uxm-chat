package com.uxplima.chat.adapter.outbound.paper;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import com.uxplima.chat.application.port.Chatter;
import com.uxplima.chat.application.port.Meta;
import net.luckperms.api.LuckPerms;
import net.luckperms.api.LuckPermsProvider;
import net.luckperms.api.model.group.Group;
import net.luckperms.api.model.user.User;
import net.luckperms.api.query.QueryOptions;
import org.jspecify.annotations.Nullable;

public final class LuckPermsMeta implements Meta {

    private final LuckPerms luckPerms = LuckPermsProvider.get();

    @Override
    public String prefix(Chatter chatter) {
        User user = user(chatter);
        String prefix = user == null ? null : user.getCachedData().getMetaData().getPrefix();
        return prefix == null ? "" : prefix;
    }

    @Override
    public String suffix(Chatter chatter) {
        User user = user(chatter);
        String suffix = user == null ? null : user.getCachedData().getMetaData().getSuffix();
        return suffix == null ? "" : suffix;
    }

    @Override
    public Optional<String> value(Chatter chatter, String key) {
        User user = user(chatter);
        return user == null
                ? Optional.empty()
                : Optional.ofNullable(user.getCachedData().getMetaData().getMetaValue(key));
    }

    public List<String> groups(Chatter chatter) {
        User user = user(chatter);
        if (user == null) {
            return List.of();
        }
        List<Group> groups = new ArrayList<>(user.getInheritedGroups(QueryOptions.nonContextual()));
        groups.sort(Comparator.comparingInt((Group group) -> group.getWeight().orElse(0))
                .reversed());
        List<String> names = new ArrayList<>();
        names.add(user.getPrimaryGroup());
        groups.stream()
                .map(Group::getName)
                .filter(name -> !names.contains(name))
                .forEach(names::add);
        return List.copyOf(names);
    }

    private @Nullable User user(Chatter chatter) {
        return luckPerms.getUserManager().getUser(chatter.id());
    }
}
