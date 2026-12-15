package com.uxplima.chat.application.message;

import com.uxplima.uxmlib.text.message.MessageKey;

public enum ChatKeys implements MessageKey {
    NOT_LOGGED_IN("chat.not-logged-in", "<etag:'CHAT'> <body>Log in before you chat."),
    MUTED("chat.muted", "<etag:'CHAT'> <body>You are muted<value><caps><until></caps><body>. <subtext><reason>"),
    MUTED_FOREVER("chat.muted-forever", "<etag:'CHAT'> <body>You are muted. <subtext><reason>"),
    LOCKED("chat.locked", "<etag:'CHAT'> <body>The chat is closed right now."),
    RULES_FIRST(
            "chat.rules-first", "<etag:'CHAT'> <body>Read the rules with <value>/rules<body> and accept them first."),
    SLOWMODE("chat.slowmode", "<etag:'CHAT'> <body>This channel is slow. Wait <value><caps><time></caps><body>."),
    TOO_LONG(
            "chat.too-long", "<etag:'CHAT'> <body>That line is too long: <value><length><body> of <value><max><body>."),
    NO_SEND("chat.no-send", "<etag:'CHAT'> <body>You cannot speak in <value><caps><channel></caps><body>."),
    CHANNEL_LOCKED("chat.channel-locked", "<etag:'CHAT'> <body><value><caps><channel></caps><body> is locked."),
    NEWCOMER_WAIT(
            "chat.newcomer-wait",
            "<etag:'CHAT'> <body>New players wait <value><caps><time></caps><body> between lines."),
    BLOCKED("chat.blocked", "<etag:'CHAT'> <body>Your line was not sent: <subtext><reason>"),
    BLOCKED_ADVERT(
            "chat.blocked-advert", "<etag:'CHAT'> <body>Your line was not sent: <subtext>it looks like an advert."),
    BLOCKED_CAPS("chat.blocked-caps", "<etag:'CHAT'> <body>Your line was not sent: <subtext>too many capital letters."),
    BLOCKED_DUPLICATE(
            "chat.blocked-duplicate", "<etag:'CHAT'> <body>Your line was not sent: <subtext>you said that already."),
    BLOCKED_FLOOD(
            "chat.blocked-flood", "<etag:'CHAT'> <body>Your line was not sent: <subtext>one character over and over."),
    BLOCKED_PARROT(
            "chat.blocked-parrot",
            "<etag:'CHAT'> <body>Your line was not sent: <subtext>another player just said that."),
    BLOCKED_PHONE(
            "chat.blocked-phone", "<etag:'CHAT'> <body>Your line was not sent: <subtext>it holds a phone number."),
    BLOCKED_REPEAT(
            "chat.blocked-repeat", "<etag:'CHAT'> <body>Your line was not sent: <subtext>the same word over and over."),
    BLOCKED_SPAM("chat.blocked-spam", "<etag:'CHAT'> <body>Your line was not sent: <subtext>too many lines too fast."),
    BLOCKED_SWEAR(
            "chat.blocked-swear",
            "<etag:'CHAT'> <body>Your line was not sent: <subtext>that language is not allowed here."),
    BLOCKED_UNICODE(
            "chat.blocked-unicode",
            "<etag:'CHAT'> <body>Your line was not sent: <subtext>characters the chat does not allow."),
    BLOCKED_WHITESPACE(
            "chat.blocked-whitespace", "<etag:'CHAT'> <body>Your line was not sent: <subtext>strange spacing."),
    SURFACE_FILTERED("chat.surface-filtered", "<etag:'CHAT'> <body>That holds words the chat does not allow."),
    NOBODY_HEARD("chat.nobody-heard", "<subtext>Nobody heard you."),
    QUOTE_HEADER("chat.quote.header", "<dim>┌ <value><player></value>: <text>"),
    QUOTE_BUTTON("chat.quote.button", "<dim>[↩]"),
    QUOTE_HOVER("chat.quote.hover", "<body>Answer with a quote"),
    QUOTE_GONE("chat.quote.gone", "<etag:'CHAT'> <body>That line is no longer in your chat."),
    OUTSIDE_LINE("chat.outside", "<dim>[<source>]</dim> <value><author><body>: <reset><text>"),
    CHAT_OFF(
            "chat.chat-off",
            "<etag:'CHAT'> <body>Public chat is off for you. Turn it on in <value>/chat settings<body>."),

    STAFF_FILTER(
            "staff.filter",
            "<tag:'FILTER'> <value><player><body> in <value><caps><channel></caps><body> (<value><caps><detector></caps><body>): <subtext><text>"),
    STAFF_PREFIX("staff.prefix", "<tag:'STAFF'> "),

    MENTION_ACTIONBAR("mention.actionbar", "<value><player><body> mentioned you"),
    MENTION_TITLE("mention.title", "<value><player>"),
    MENTION_SUBTITLE("mention.subtitle", "<body>mentioned you"),
    MENTION_BOSSBAR("mention.bossbar", "<value><player><body> mentioned you in <value><caps><channel></caps>"),

    CHANNEL_SWITCHED("channel.switched", "<tag:'CHANNEL'> <body>You now speak in <value><caps><channel></caps><body>."),
    CHANNEL_JOINED("channel.joined", "<tag:'CHANNEL'> <body>You now hear <value><caps><channel></caps><body>."),
    CHANNEL_LEFT("channel.left", "<tag:'CHANNEL'> <body>You no longer hear <value><caps><channel></caps><body>."),
    CHANNEL_UNKNOWN("channel.unknown", "<etag:'CHANNEL'> <body>There is no channel <value><input><body>."),
    CHANNEL_NO_READ("channel.no-read", "<etag:'CHANNEL'> <body>You cannot hear <value><caps><channel></caps><body>."),
    CHANNEL_CANNOT_LEAVE("channel.cannot-leave", "<etag:'CHANNEL'> <body>You cannot leave the default channel."),
    CHANNEL_LIST_HEADER("channel.list-header", "<h:'Channels'>"),
    CHANNEL_LIST_ENTRY("channel.list-entry", "<value><caps><channel></caps><body> <subtext><caps><state></caps>"),
    CHANNEL_STATE_ACTIVE("channel.state-active", "speaking here"),
    CHANNEL_STATE_LISTENING("channel.state-listening", "listening"),
    CHANNEL_STATE_AVAILABLE("channel.state-available", "available"),
    CHANNEL_INFO(
            "channel.info",
            "<h:'<channel>'> <body>Kind <value><caps><kind></caps><body>, scope <value><caps><scope></caps><body>, slowmode <value><caps><slowmode></caps><body>, listeners <value><listeners>"),
    CHANNEL_LOCK("channel.lock", "<tag:'CHANNEL'> <value><caps><channel></caps><body> is locked."),
    CHANNEL_UNLOCK("channel.unlock", "<tag:'CHANNEL'> <value><caps><channel></caps><body> is open."),
    CHANNEL_SLOWMODE_SET(
            "channel.slowmode-set",
            "<tag:'CHANNEL'> <body>Slowmode in <value><caps><channel></caps><body> is <value><caps><time></caps><body>."),
    CHANNEL_FORCED(
            "channel.forced",
            "<tag:'CHANNEL'> <value><player><body> now speaks in <value><caps><channel></caps><body>."),
    CHANNEL_KICKED(
            "channel.kicked",
            "<tag:'CHANNEL'> <value><player><body> no longer hears <value><caps><channel></caps><body>."),
    CHANNEL_KICKED_YOU(
            "channel.kicked-you", "<etag:'CHANNEL'> <body>You were removed from <value><caps><channel></caps><body>."),
    PLAYER_UNKNOWN("player.unknown", "<etag:'ERROR'> <body>Nobody called <value><input><body> is online.");

    private final String path;
    private final String defaultTemplate;

    ChatKeys(String path, String defaultTemplate) {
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
