package com.uxplima.chat.application.port;

import java.util.List;
import java.util.UUID;

public interface QuickReplyStore {

    List<String> of(UUID owner);

    void save(UUID owner, List<String> replies);
}
