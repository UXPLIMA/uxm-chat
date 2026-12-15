package com.uxplima.chat.application.port;

import java.util.Map;
import java.util.UUID;

import com.uxplima.uxmlib.text.message.MessageKey;

public interface PlayerNotices {

    void tell(UUID player, MessageKey key, Map<String, String> values);
}
