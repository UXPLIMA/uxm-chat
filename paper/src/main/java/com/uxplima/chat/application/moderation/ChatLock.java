package com.uxplima.chat.application.moderation;

import com.uxplima.chat.application.Permissions;

public final class ChatLock {

    public static final String BYPASS = Permissions.BYPASS_LOCK;

    private volatile boolean locked;

    public boolean locked() {
        return locked;
    }

    public void set(boolean locked) {
        this.locked = locked;
    }
}
