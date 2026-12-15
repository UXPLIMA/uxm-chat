package com.uxplima.chat.adapter.inbound.command;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.bukkit.entity.Player;

import com.uxplima.chat.application.Permissions;
import com.uxplima.chat.application.announce.Announcer;
import com.uxplima.chat.application.announce.BundleDirectory;
import com.uxplima.chat.application.message.Keys;
import com.uxplima.chat.application.port.Chatter;
import com.uxplima.chat.domain.announce.Announcement;
import com.uxplima.chat.domain.announce.Bundle;
import com.uxplima.chat.domain.announce.Surface;
import com.uxplima.uxmlib.command.Sender;
import com.uxplima.uxmlib.command.annotation.SuggestUsing;
import com.uxplima.uxmlib.command.annotation.annotations.Arg;
import com.uxplima.uxmlib.command.annotation.annotations.FromConfig;
import com.uxplima.uxmlib.command.annotation.annotations.Permission;
import com.uxplima.uxmlib.command.annotation.annotations.PlayerOnly;
import com.uxplima.uxmlib.command.annotation.annotations.Subcommand;
import com.uxplima.uxmlib.text.Text;
import com.uxplima.uxmlib.text.message.Messages;

@FromConfig(
        value = AnnouncementsCommand.KEY,
        fallbackName = "announcements",
        description = "List, preview and say announcements")
public final class AnnouncementsCommand {

    public static final String KEY = "announcements";

    public static final String IDS = "uxmchat:announcements";

    private final BundleDirectory bundles;
    private final Announcer announcer;
    private final Messages messages;
    private final Function<Player, Optional<Chatter>> chatters;

    public AnnouncementsCommand(
            BundleDirectory bundles,
            Announcer announcer,
            Messages messages,
            Function<Player, Optional<Chatter>> chatters) {
        this.bundles = Objects.requireNonNull(bundles, "bundles");
        this.announcer = Objects.requireNonNull(announcer, "announcer");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.chatters = Objects.requireNonNull(chatters, "chatters");
    }

    public static List<String> ids(List<Bundle> bundles) {
        return bundles.stream()
                .sorted(Comparator.comparing(Bundle::id))
                .flatMap(bundle -> bundle.announcements().stream().map(one -> bundle.id() + "/" + one.id()))
                .toList();
    }

    @Subcommand("")
    @Permission(Permissions.EDITOR_ANNOUNCEMENTS)
    public void list(Sender sender) {
        List<Bundle> all = bundles.current().stream()
                .sorted(Comparator.comparing(Bundle::id))
                .toList();
        int count =
                all.stream().mapToInt(bundle -> bundle.announcements().size()).sum();
        if (count == 0) {
            messages.send(sender.bukkit(), Keys.ANNOUNCEMENTS_EMPTY);
            return;
        }
        messages.send(sender.bukkit(), Keys.ANNOUNCEMENTS_HEADER, Text.placeholder("count", String.valueOf(count)));
        for (Bundle bundle : all) {
            for (Announcement one : bundle.announcements()) {
                messages.send(
                        sender.bukkit(),
                        one.enabled() ? Keys.ANNOUNCEMENTS_ENTRY_ON : Keys.ANNOUNCEMENTS_ENTRY_OFF,
                        Text.placeholder("id", bundle.id() + "/" + one.id()),
                        Text.placeholder(
                                "surfaces",
                                one.surfaces().stream()
                                        .sorted()
                                        .map(Surface::word)
                                        .collect(Collectors.joining(", "))));
            }
        }
    }

    @FromConfig(value = "preview", fallbackName = "preview", description = "See an announcement as players do")
    @Permission(Permissions.EDITOR_ANNOUNCEMENTS)
    @PlayerOnly
    public void preview(Sender sender, @Arg("announcement") @SuggestUsing(IDS) String id) {
        Player me = sender.player().orElseThrow();
        Optional<Announcement> found = find(id);
        if (found.isEmpty()) {
            messages.send(me, Keys.ANNOUNCEMENTS_UNKNOWN, Text.placeholder("id", id));
            return;
        }
        chatters.apply(me).ifPresent(chatter -> announcer.preview(chatter, found.get()));
    }

    @FromConfig(value = "say", fallbackName = "say", description = "Say an announcement now")
    @Permission(Permissions.EDITOR_ANNOUNCEMENTS)
    public void say(Sender sender, @Arg("announcement") @SuggestUsing(IDS) String id) {
        Optional<Announcement> found = find(id);
        if (found.isEmpty()) {
            messages.send(sender.bukkit(), Keys.ANNOUNCEMENTS_UNKNOWN, Text.placeholder("id", id));
            return;
        }
        announcer.say(found.get());
        messages.send(sender.bukkit(), Keys.ANNOUNCEMENTS_SAID, Text.placeholder("id", id));
    }

    private Optional<Announcement> find(String written) {
        int slash = written.indexOf('/');
        if (slash <= 0) {
            return Optional.empty();
        }
        String bundle = written.substring(0, slash);
        String id = written.substring(slash + 1);
        return bundles.current().stream()
                .filter(one -> one.id().equals(bundle))
                .flatMap(one -> one.announcements().stream())
                .filter(one -> one.id().equals(id))
                .findFirst();
    }
}
