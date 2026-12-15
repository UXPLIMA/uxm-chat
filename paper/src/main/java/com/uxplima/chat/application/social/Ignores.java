package com.uxplima.chat.application.social;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.chat.application.Permissions;
import com.uxplima.chat.application.Reply;
import com.uxplima.chat.application.message.SocialKeys;
import com.uxplima.chat.application.port.Chatter;
import com.uxplima.chat.application.port.IgnoreStore;
import com.uxplima.chat.application.port.NameIndex;
import com.uxplima.chat.application.port.Online;
import com.uxplima.chat.domain.account.NameRecord;
import com.uxplima.chat.domain.social.IgnoreList;
import com.uxplima.chat.domain.social.IgnoreMode;
import com.uxplima.uxmlib.text.Text;

public final class Ignores {

    public static final String UNIGNORABLE = Permissions.UNIGNORABLE;

    private final IgnoreStore store;
    private final NameIndex names;
    private final Online online;

    public Ignores(IgnoreStore store, NameIndex names, Online online) {
        this.store = Objects.requireNonNull(store, "store");
        this.names = Objects.requireNonNull(names, "names");
        this.online = Objects.requireNonNull(online, "online");
    }

    public Reply ignore(Chatter owner, String targetName, IgnoreMode mode) {
        Optional<NameRecord> target = names.byName(targetName);
        if (target.isEmpty()) {
            return Reply.of(SocialKeys.PM_NEVER_PLAYED, Text.placeholder("input", targetName));
        }
        NameRecord record = target.get();
        if (record.id().equals(owner.id())) {
            return Reply.of(SocialKeys.IGNORE_SELF);
        }
        if (online.byId(record.id())
                .map(chatter -> chatter.hasPermission(UNIGNORABLE))
                .orElse(false)) {
            return Reply.of(SocialKeys.IGNORE_PROTECTED, Text.placeholder("player", record.name()));
        }
        store.save(store.of(owner.id()).ignore(record.id(), mode));
        return Reply.of(
                SocialKeys.IGNORE_ADDED,
                Text.placeholder("player", record.name()),
                Text.placeholder("mode", mode.name().toLowerCase(java.util.Locale.ROOT)));
    }

    public Reply unignore(Chatter owner, String targetName) {
        Optional<NameRecord> target = names.byName(targetName);
        IgnoreList list = store.of(owner.id());
        if (target.isEmpty() || !list.ignored().containsKey(target.get().id())) {
            return Reply.of(SocialKeys.IGNORE_NOT, Text.placeholder("player", targetName));
        }
        store.save(list.unignore(target.get().id()));
        return Reply.of(
                SocialKeys.IGNORE_REMOVED,
                Text.placeholder("player", target.get().name()));
    }

    public List<Reply> list(Chatter owner) {
        Map<java.util.UUID, IgnoreMode> ignored = store.of(owner.id()).ignored();
        if (ignored.isEmpty()) {
            return List.of(Reply.of(SocialKeys.IGNORE_LIST_EMPTY));
        }
        List<Reply> lines = new ArrayList<>();
        lines.add(Reply.of(SocialKeys.IGNORE_LIST_HEADER));
        ignored.forEach((id, mode) -> lines.add(Reply.of(
                SocialKeys.IGNORE_LIST_ENTRY,
                Text.placeholder("player", names.byId(id).map(NameRecord::name).orElse(id.toString())),
                Text.placeholder("mode", mode.name().toLowerCase(java.util.Locale.ROOT)))));
        return lines;
    }
}
