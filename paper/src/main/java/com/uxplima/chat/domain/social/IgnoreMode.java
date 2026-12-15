package com.uxplima.chat.domain.social;

public enum IgnoreMode {
    ALL,
    CHAT,
    PM,
    MENTION;

    public boolean covers(IgnoreMode asked) {
        return this == ALL || this == asked;
    }
}
