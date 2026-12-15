package com.uxplima.chat.application.social;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;
import java.util.regex.Pattern;

import com.uxplima.chat.application.Reply;
import com.uxplima.chat.application.chat.ChatService;
import com.uxplima.chat.application.message.SocialKeys;
import com.uxplima.chat.application.port.Chatter;
import com.uxplima.chat.application.port.NameIndex;
import com.uxplima.chat.application.port.NickStore;
import com.uxplima.chat.application.port.Online;
import com.uxplima.chat.application.text.ColourCodes;
import com.uxplima.chat.domain.account.NameRecord;
import com.uxplima.uxmlib.text.Text;

public final class Nicks {

    public record Settings(int minLength, int maxLength, Pattern allowed, List<String> blocked) {

        public Settings {
            Objects.requireNonNull(allowed, "allowed");
            blocked = List.copyOf(blocked);
        }
    }

    private final Supplier<Settings> settings;
    private final NickStore store;
    private final NameIndex names;
    private final Online online;

    public Nicks(Supplier<Settings> settings, NickStore store, NameIndex names, Online online) {
        this.settings = Objects.requireNonNull(settings, "settings");
        this.store = Objects.requireNonNull(store, "store");
        this.names = Objects.requireNonNull(names, "names");
        this.online = Objects.requireNonNull(online, "online");
    }

    public Reply set(Chatter actor, UUID target, String targetName, String raw) {
        Settings current = settings.get();
        String plain = ColourCodes.strip(raw);
        int length = plain.codePointCount(0, plain.length());
        if (length < current.minLength()
                || length > current.maxLength()
                || !current.allowed().matcher(plain).matches()) {
            return Reply.of(
                    SocialKeys.NICK_INVALID,
                    Text.placeholder("min", Integer.toString(current.minLength())),
                    Text.placeholder("max", Integer.toString(current.maxLength())));
        }
        String key = plain.toLowerCase(Locale.ROOT);
        if (current.blocked().stream().anyMatch(key::contains)) {
            return Reply.of(SocialKeys.NICK_BLOCKED);
        }
        if (store.holderOf(key).filter(holder -> !holder.equals(target)).isPresent()) {
            return Reply.of(SocialKeys.NICK_TAKEN, Text.placeholder("input", plain));
        }
        if (names.byName(plain)
                .map(NameRecord::id)
                .filter(id -> !id.equals(target))
                .isPresent()) {
            return Reply.of(SocialKeys.NICK_REAL_NAME);
        }
        String source = ColourCodes.source(raw, ChatService.allowedCodes(actor));
        store.save(target, source, key);
        return actor.id().equals(target)
                ? Reply.of(SocialKeys.NICK_SET, Text.parsed("nick", source))
                : Reply.of(
                        SocialKeys.NICK_SET_OTHER, Text.placeholder("player", targetName), Text.parsed("nick", source));
    }

    public Reply clear(UUID target) {
        store.clear(target);
        return Reply.of(SocialKeys.NICK_CLEARED);
    }

    public Optional<String> of(UUID player) {
        return store.of(player);
    }

    public Reply realName(String input) {
        String wanted = ColourCodes.strip(input).toLowerCase(Locale.ROOT);
        for (Chatter chatter : online.all()) {
            Optional<String> nick = store.of(chatter.id());
            if (nick.isPresent()
                    && Text.plain(Text.mini(nick.get()))
                            .toLowerCase(Locale.ROOT)
                            .equals(wanted)) {
                return Reply.of(
                        SocialKeys.REALNAME,
                        Text.parsed("nick", nick.get()),
                        Text.placeholder("player", chatter.name()));
            }
        }
        return Reply.of(SocialKeys.REALNAME_NONE, Text.placeholder("input", input));
    }
}
