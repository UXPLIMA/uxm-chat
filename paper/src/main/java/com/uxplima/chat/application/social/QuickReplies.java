package com.uxplima.chat.application.social;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.IntSupplier;

import com.uxplima.chat.application.Reply;
import com.uxplima.chat.application.message.SocialKeys;
import com.uxplima.chat.application.port.Chatter;
import com.uxplima.chat.application.port.QuickReplyStore;
import com.uxplima.uxmlib.text.Text;

public final class QuickReplies {

    private final QuickReplyStore store;
    private final PrivateMessages messages;
    private final IntSupplier cap;

    public QuickReplies(QuickReplyStore store, PrivateMessages messages, IntSupplier cap) {
        this.store = Objects.requireNonNull(store, "store");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.cap = Objects.requireNonNull(cap, "cap");
    }

    public Reply add(Chatter owner, String text) {
        List<String> replies = new ArrayList<>(store.of(owner.id()));
        if (replies.size() >= cap.getAsInt()) {
            return Reply.of(SocialKeys.QUICK_FULL, Text.placeholder("max", Integer.toString(cap.getAsInt())));
        }
        replies.add(text);
        store.save(owner.id(), replies);
        return Reply.of(SocialKeys.QUICK_SAVED, Text.placeholder("slot", Integer.toString(replies.size())));
    }

    public Reply remove(Chatter owner, int slot) {
        List<String> replies = new ArrayList<>(store.of(owner.id()));
        if (slot < 1 || slot > replies.size()) {
            return none(slot);
        }
        replies.remove(slot - 1);
        store.save(owner.id(), replies);
        return Reply.of(SocialKeys.QUICK_REMOVED, Text.placeholder("slot", Integer.toString(slot)));
    }

    public List<Reply> list(Chatter owner) {
        List<String> replies = store.of(owner.id());
        List<Reply> lines = new ArrayList<>();
        lines.add(Reply.of(SocialKeys.QUICK_LIST_HEADER));
        for (int slot = 1; slot <= replies.size(); slot++) {
            lines.add(Reply.of(
                    SocialKeys.QUICK_LIST_ENTRY,
                    Text.placeholder("slot", Integer.toString(slot)),
                    Text.placeholder("message", replies.get(slot - 1))));
        }
        return lines;
    }

    public Optional<Reply> use(Chatter owner, int slot) {
        List<String> replies = store.of(owner.id());
        if (slot < 1 || slot > replies.size()) {
            return Optional.of(none(slot));
        }
        messages.reply(owner, replies.get(slot - 1));
        return Optional.empty();
    }

    public List<String> of(Chatter owner) {
        return store.of(owner.id());
    }

    private static Reply none(int slot) {
        return Reply.of(SocialKeys.QUICK_NONE, Text.placeholder("slot", Integer.toString(slot)));
    }
}
