package com.uxplima.chat.application.message;

import com.uxplima.uxmlib.text.message.MessageKey;

public enum SnapshotKeys implements MessageKey {
    TOKEN_INVENTORY("snapshot.token.inventory", "<value>[<player>'s inventory]"),
    TOKEN_ENDER("snapshot.token.ender", "<value>[<player>'s ender chest]"),
    TOKEN_SHULKER("snapshot.token.shulker", "<value>[<player>'s shulker box]"),
    HOVER("snapshot.hover", "<body>Click to look inside"),
    TITLE_INVENTORY("snapshot.title.inventory", "<player>'s inventory"),
    TITLE_ENDER("snapshot.title.ender", "<player>'s ender chest"),
    TITLE_SHULKER("snapshot.title.shulker", "<player>'s shulker box"),
    GONE("snapshot.gone", "<etag:'CHAT'> <body>That snapshot has expired."),
    FORM_ITEM("snapshot.form.item", "<amount>x <item>"),
    FORM_EMPTY("snapshot.form.empty", "Nothing inside."),
    FORM_CLOSE("snapshot.form.close", "Close");

    private final String path;
    private final String defaultTemplate;

    SnapshotKeys(String path, String defaultTemplate) {
        this.path = path;
        this.defaultTemplate = defaultTemplate;
    }

    @Override
    public String path() {
        return path;
    }

    @Override
    public String defaultTemplate() {
        return defaultTemplate;
    }
}
