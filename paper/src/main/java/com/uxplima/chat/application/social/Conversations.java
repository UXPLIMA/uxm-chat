package com.uxplima.chat.application.social;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.uxplima.chat.application.Reply;
import com.uxplima.chat.application.message.SocialKeys;
import com.uxplima.uxmlib.text.Text;

public final class Conversations {

    private final Map<UUID, String> partners = new ConcurrentHashMap<>();

    public Reply toggle(UUID player, Optional<String> partner) {
        if (partner.isEmpty() || partner.get().equalsIgnoreCase(partners.get(player))) {
            partners.remove(player);
            return Reply.of(SocialKeys.CONVERSATION_OFF);
        }
        partners.put(player, partner.get());
        return Reply.of(SocialKeys.CONVERSATION_ON, Text.placeholder("to", partner.get()));
    }

    public Optional<String> partnerOf(UUID player) {
        return Optional.ofNullable(partners.get(player));
    }

    public void forget(UUID player) {
        partners.remove(player);
    }
}
