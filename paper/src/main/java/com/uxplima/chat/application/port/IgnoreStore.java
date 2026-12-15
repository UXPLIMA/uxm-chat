package com.uxplima.chat.application.port;

import java.util.UUID;

import com.uxplima.chat.domain.social.IgnoreList;

public interface IgnoreStore {

    IgnoreList of(UUID owner);

    void save(IgnoreList list);
}
