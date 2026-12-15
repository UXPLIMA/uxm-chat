package com.uxplima.chat.application.message;

import com.uxplima.uxmlib.text.message.MessageKey;

public enum SocialKeys implements MessageKey {
    PM_TO("pm.to", "<subtext>[me -> <value><to><subtext>] <body><message>"),
    PM_FROM("pm.from", "<subtext>[<value><from><subtext> -> me] <body><message>"),
    PM_SPY("pm.spy", "<tag:'SPY'> <subtext><from> -> <to>: <body><message>"),
    PM_QUEUED_LINE("pm.queued-line", "<subtext>[while away] [<value><from><subtext> -> me] <body><message>"),
    PM_QUEUED("pm.queued", "<tag:'MSG'> <value><to><body> is offline and gets your message when they join."),
    PM_QUEUE_FULL("pm.queue-full", "<etag:'MSG'> <value><to><body> has too many messages waiting already."),
    PM_UNREACHABLE("pm.unreachable", "<etag:'MSG'> <value><to><body> does not take private messages."),
    PM_FRIENDS_ONLY("pm.friends-only", "<etag:'MSG'> <value><to><body> takes private messages from friends only."),
    PM_AWAY("pm.away", "<tag:'MSG'> <value><to><body> is away: <subtext><reply>"),
    PM_SELF("pm.self", "<etag:'MSG'> <body>You cannot message yourself."),
    PM_COOLDOWN("pm.cooldown", "<etag:'MSG'> <body>Wait <value><caps><time></caps><body> before the next message."),
    PM_TOO_LONG(
            "pm.too-long", "<etag:'MSG'> <body>That message is too long: <value><length><body> of <value><max><body>."),
    PM_NOBODY_TO_REPLY("pm.nobody-to-reply", "<etag:'MSG'> <body>Nobody has messaged you yet."),
    PM_NEVER_PLAYED("pm.never-played", "<etag:'MSG'> <body>Nobody called <value><input><body> has played here."),
    CONVERSATION_ON(
            "conversation.on",
            "<tag:'MSG'> <body>Everything you type now goes to <value><to><body>. <subtext>Run it again to stop."),
    CONVERSATION_OFF("conversation.off", "<tag:'MSG'> <body>Your lines go to the channel again."),

    ME("me.line", "<subtext>* <reset><display> <body><action>"),

    IGNORE_ADDED(
            "ignore.added",
            "<tag:'IGNORE'> <body>You now ignore <value><player><body> (<value><caps><mode></caps><body>)."),
    IGNORE_REMOVED("ignore.removed", "<tag:'IGNORE'> <body>You no longer ignore <value><player><body>."),
    IGNORE_NOT("ignore.not", "<etag:'IGNORE'> <body>You do not ignore <value><player><body>."),
    IGNORE_SELF("ignore.self", "<etag:'IGNORE'> <body>You cannot ignore yourself."),
    IGNORE_PROTECTED("ignore.protected", "<etag:'IGNORE'> <value><player><body> cannot be ignored."),
    IGNORE_LIST_HEADER("ignore.list-header", "<h:'Ignored'>"),
    IGNORE_LIST_ENTRY("ignore.list-entry", "<value><player><body> <subtext><caps><mode></caps>"),
    IGNORE_LIST_EMPTY("ignore.list-empty", "<tag:'IGNORE'> <body>You ignore nobody."),

    FRIEND_REQUEST_SENT("friend.request-sent", "<tag:'FRIEND'> <body>Friend request sent to <value><player><body>."),
    FRIEND_REQUEST_GOT(
            "friend.request-got",
            "<tag:'FRIEND'> <value><player><body> wants to be friends. <accept_run><value>[accept]</accept_run> <deny_run><subtext>[deny]</deny_run>"),
    FRIEND_REQUEST_ALREADY("friend.request-already", "<etag:'FRIEND'> <body>You already asked <value><player><body>."),
    FRIEND_NO_REQUEST("friend.no-request", "<etag:'FRIEND'> <value><player><body> has not asked you."),
    FRIEND_DENIED("friend.denied", "<tag:'FRIEND'> <body>You turned down <value><player><body>."),
    FRIEND_ADDED("friend.added", "<tag:'FRIEND'> <body>You and <value><player><body> are friends now."),
    FRIEND_REMOVED("friend.removed", "<tag:'FRIEND'> <body>You and <value><player><body> are no longer friends."),
    FRIEND_ALREADY("friend.already", "<etag:'FRIEND'> <body>You and <value><player><body> are friends already."),
    FRIEND_NOT("friend.not", "<etag:'FRIEND'> <body>You and <value><player><body> are not friends."),
    FRIEND_SELF("friend.self", "<etag:'FRIEND'> <body>You cannot befriend yourself."),
    FRIEND_CAP("friend.cap", "<etag:'FRIEND'> <body>You have <value><max><body> friends, the most you may have."),
    FRIEND_THEIR_CAP("friend.their-cap", "<etag:'FRIEND'> <value><player><body> has as many friends as they may."),
    FRIEND_FAVOURITE("friend.favourite", "<tag:'FRIEND'> <value><player><body> is a favourite now."),
    FRIEND_UNFAVOURITE("friend.unfavourite", "<tag:'FRIEND'> <value><player><body> is no longer a favourite."),
    FRIEND_LIST_HEADER("friend.list-header", "<h:'Friends'>"),
    FRIEND_LIST_ONLINE("friend.list-online", "<value><player><body> <subtext>on <server>"),
    FRIEND_LIST_OFFLINE("friend.list-offline", "<body><player> <subtext>offline"),
    FRIEND_LIST_EMPTY("friend.list-empty", "<tag:'FRIEND'> <body>You have no friends here yet."),
    FRIEND_REQUESTS_HEADER("friend.requests-header", "<h:'Friend requests'>"),
    FRIEND_JOINED("friend.joined", "<tag:'FRIEND'> <value><player><body> came online."),
    FRIEND_LEFT("friend.left", "<tag:'FRIEND'> <value><player><body> went offline."),

    MAIL_SENT("mail.sent", "<tag:'MAIL'> <body>Letter sent to <value><player><body>."),
    MAIL_FULL("mail.full", "<etag:'MAIL'> <body>The inbox of <value><player><body> is full."),
    MAIL_UNREAD(
            "mail.unread",
            "<tag:'MAIL'> <body>You have <value><count><body> unread letters. <read_run><value>[read]</read_run>"),
    MAIL_HEADER("mail.header", "<h:'Mail <page>/<pages>'>"),
    MAIL_ENTRY("mail.entry", "<subtext><when> <value><from><body>: <message>"),
    MAIL_EMPTY("mail.empty", "<tag:'MAIL'> <body>Your inbox is empty."),
    MAIL_CLEARED("mail.cleared", "<tag:'MAIL'> <body>Your inbox is empty now."),

    QUICK_SAVED("quick.saved", "<tag:'QUICK'> <body>Saved as quick reply <value><slot><body>."),
    QUICK_REMOVED("quick.removed", "<tag:'QUICK'> <body>Quick reply <value><slot><body> removed."),
    QUICK_NONE("quick.none", "<etag:'QUICK'> <body>There is no quick reply <value><slot><body>."),
    QUICK_FULL("quick.full", "<etag:'QUICK'> <body>You have <value><max><body> quick replies, the most you may have."),
    QUICK_LIST_HEADER("quick.list-header", "<h:'Quick replies'>"),
    QUICK_LIST_ENTRY("quick.list-entry", "<value><slot><body> <message>"),

    NICK_SET("nick.set", "<tag:'NICK'> <body>Your name in chat is now <reset><nick><body>."),
    NICK_SET_OTHER(
            "nick.set-other", "<tag:'NICK'> <body>The name of <value><player><body> is now <reset><nick><body>."),
    NICK_CLEARED("nick.cleared", "<tag:'NICK'> <body>Your name in chat is your own again."),
    NICK_TAKEN("nick.taken", "<etag:'NICK'> <body>Somebody already uses <value><input><body>."),
    NICK_INVALID(
            "nick.invalid",
            "<etag:'NICK'> <body>A nick is <value><min><body> to <value><max><body> letters, digits or underscores."),
    NICK_BLOCKED("nick.blocked", "<etag:'NICK'> <body>That nick is not allowed."),
    NICK_REAL_NAME("nick.real-name", "<etag:'NICK'> <body>A nick cannot be another player's name."),
    REALNAME("nick.realname", "<tag:'NICK'> <reset><nick><body> is <value><player><body>."),
    REALNAME_NONE("nick.realname-none", "<etag:'NICK'> <body>Nobody online goes by <value><input><body>.");

    private final String path;
    private final String defaultTemplate;

    SocialKeys(String path, String defaultTemplate) {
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
