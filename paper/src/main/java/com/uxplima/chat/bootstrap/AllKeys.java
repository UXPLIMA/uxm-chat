package com.uxplima.chat.bootstrap;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

import com.uxplima.chat.application.message.ChatKeys;
import com.uxplima.chat.application.message.CosmeticKeys;
import com.uxplima.chat.application.message.EditorKeys;
import com.uxplima.chat.application.message.GameKeys;
import com.uxplima.chat.application.message.Keys;
import com.uxplima.chat.application.message.MenuKeys;
import com.uxplima.chat.application.message.ModerationKeys;
import com.uxplima.chat.application.message.SnapshotKeys;
import com.uxplima.chat.application.message.SocialKeys;
import com.uxplima.chat.application.message.StaffKeys;
import com.uxplima.uxmlib.text.message.MessageKey;

final class AllKeys {

    private static final List<MessageKey> ALL;
    private static final Map<String, MessageKey> BY_PATH;

    static {
        List<MessageKey> all = new ArrayList<>();
        Collections.addAll(all, Keys.values());
        Collections.addAll(all, ChatKeys.values());
        Collections.addAll(all, SocialKeys.values());
        Collections.addAll(all, ModerationKeys.values());
        Collections.addAll(all, CosmeticKeys.values());
        Collections.addAll(all, StaffKeys.values());
        Collections.addAll(all, GameKeys.values());
        Collections.addAll(all, MenuKeys.values());
        Collections.addAll(all, EditorKeys.values());
        Collections.addAll(all, SnapshotKeys.values());
        ALL = List.copyOf(all);
        Map<String, MessageKey> byPath = new java.util.HashMap<>();
        all.forEach(key -> byPath.put(key.path(), key));
        BY_PATH = Map.copyOf(byPath);
    }

    private AllKeys() {}

    static List<MessageKey> all() {
        return ALL;
    }

    static Function<String, Optional<MessageKey>> finder() {
        return path -> Optional.ofNullable(BY_PATH.get(path));
    }
}
