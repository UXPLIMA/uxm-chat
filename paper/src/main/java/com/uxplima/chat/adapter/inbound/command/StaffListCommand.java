package com.uxplima.chat.adapter.inbound.command;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.stream.Collectors;

import com.uxplima.chat.application.Permissions;
import com.uxplima.chat.application.message.StaffKeys;
import com.uxplima.chat.application.port.Roster;
import com.uxplima.uxmlib.command.Sender;
import com.uxplima.uxmlib.command.annotation.annotations.FromConfig;
import com.uxplima.uxmlib.command.annotation.annotations.Permission;
import com.uxplima.uxmlib.command.annotation.annotations.Subcommand;
import com.uxplima.uxmlib.text.Text;
import com.uxplima.uxmlib.text.message.Messages;

@FromConfig(value = StaffListCommand.KEY, fallbackName = "stafflist", description = "List the staff who are online")
public final class StaffListCommand {

    public static final String KEY = "staff-list";
    public static final String SEE_VANISHED = Permissions.STAFFLIST_VANISHED;

    private final Roster roster;
    private final Messages messages;

    public StaffListCommand(Roster roster, Messages messages) {
        this.roster = Objects.requireNonNull(roster, "roster");
        this.messages = Objects.requireNonNull(messages, "messages");
    }

    @Subcommand("")
    @Permission(Permissions.STAFFLIST)
    public void list(Sender sender) {
        var audience = sender.bukkit();
        boolean seesVanished = audience.hasPermission(SEE_VANISHED);
        Map<String, List<String>> byServer = new TreeMap<>(roster.all().stream()
                .filter(Roster.Entry::staff)
                .filter(entry -> seesVanished || !entry.vanished())
                .sorted(Comparator.comparing(Roster.Entry::name, String.CASE_INSENSITIVE_ORDER))
                .collect(Collectors.groupingBy(
                        Roster.Entry::server, Collectors.mapping(Roster.Entry::name, Collectors.toList()))));
        if (byServer.isEmpty()) {
            messages.send(audience, StaffKeys.STAFF_LIST_EMPTY);
            return;
        }
        messages.send(audience, StaffKeys.STAFF_LIST_HEADER);
        byServer.forEach((server, names) -> messages.send(
                audience,
                StaffKeys.STAFF_LIST_SERVER,
                Text.placeholder("server", server),
                Text.placeholder("count", Integer.toString(names.size())),
                Text.placeholder("names", String.join(", ", names))));
    }
}
