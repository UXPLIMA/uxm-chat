package com.uxplima.chat.protocol;

public final class Topics {

    public static final String LINE = "chat.line";
    public static final String DELETE = "chat.delete";
    public static final String PRIVATE = "chat.private";
    public static final String PRESENCE = "chat.presence";
    public static final String INVALIDATE = "chat.invalidate";
    public static final String STAFF = "chat.staff";
    public static final String BROADCAST = "chat.broadcast";
    public static final String NOTICE = "chat.notice";
    public static final String PRIVATE_ANSWER = "chat.private-answer";
    public static final String GAME = "chat.game";
    public static final String ROUTE = "chat.route";
    public static final String CONTROL = "chat.control";

    public static final String REDIS_PREFIX = "uxmchat";

    private Topics() {}
}
