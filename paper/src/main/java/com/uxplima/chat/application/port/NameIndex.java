package com.uxplima.chat.application.port;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.chat.domain.account.NameRecord;

public interface NameIndex {

    void record(NameRecord record);

    Optional<NameRecord> byName(String name);

    Optional<NameRecord> byId(UUID id);

    List<String> startingWith(String prefix, int limit);
}
