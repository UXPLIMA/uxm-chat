package com.uxplima.chat.application.message;

import com.uxplima.uxmlib.text.message.MessageKey;

public enum StaffKeys implements MessageKey {
    STAFF_JOINED("network.staff-joined", "<tag:'STAFF'> <value><player><body> came onto <value><server><body>."),
    STAFF_MOVED(
            "network.staff-moved",
            "<tag:'STAFF'> <value><player><body> moved from <value><from><body> to <value><to><body>."),
    STAFF_LIST_HEADER("staff-list.header", "<h:'Staff online'>"),
    STAFF_LIST_SERVER("staff-list.server", "<value><server> <subtext>(<count>)<body>: <names>"),
    STAFF_LIST_EMPTY("staff-list.empty", "<tag:'STAFF'> <body>No staff are online."),
    HELPOP_SENT("helpop.sent", "<tag:'HELP'> <body>Staff have your question."),
    HELPOP_COOLDOWN(
            "helpop.cooldown", "<etag:'HELP'> <body>Wait <value><caps><time></caps><body> before asking again."),
    STAFF_HELPOP("staff.helpop", "<tag:'HELP'> <value><player><body> on <value><server><body>: <text>"),
    BROADCAST("broadcast.line", "<tag:'BROADCAST'> <reset><text>"),
    CLEARED("clear.cleared", "<tag:'CHAT'> <body>The chat was cleared by <value><staff><body>."),
    CLEARED_SELF("clear.self", "<tag:'CHAT'> <body>Your chat is clear."),
    LOCKED("lock.locked", "<tag:'CHAT'> <body>The chat is closed by <value><staff><body>."),
    UNLOCKED("lock.unlocked", "<tag:'CHAT'> <body>The chat is open again."),
    LINE_DELETED("delete.done", "<tag:'CHAT'> <body>The line is gone."),
    LINE_NOT_FOUND("delete.not-found", "<etag:'CHAT'> <body>That line is no longer here."),
    DELETE_BUTTON("delete.button", "<dim>[x]"),
    DELETE_HOVER("delete.hover", "<body>Remove this line for everyone"),
    BOSSBAR_SENT("bossbar.sent", "<tag:'BAR'> <body>The bar is up for <value><count><body> players."),
    POLL_STARTED("poll.started", "<tag:'POLL'> <value><question> <subtext>(<caps><time></caps>)"),
    POLL_OPTION("poll.option", "  <vote_run><value>[<number>]</vote_run> <body><answer>"),
    POLL_VOTED("poll.voted", "<tag:'POLL'> <body>Your vote is for <value><answer><body>."),
    POLL_NONE("poll.none", "<etag:'POLL'> <body>There is no poll running."),
    POLL_RUNNING("poll.running", "<etag:'POLL'> <body>A poll is running already."),
    POLL_BAD("poll.bad", "<etag:'POLL'> <body>Write a question and at least two answers, split by |."),
    POLL_NO_OPTION("poll.no-option", "<etag:'POLL'> <body>There is no answer <value><number><body>."),
    POLL_RESULT_HEADER("poll.result-header", "<tag:'POLL'> <value><question>"),
    POLL_RESULT("poll.result", "  <body><answer> <value><votes> <subtext>(<percent>%)"),
    RULES_HEADER("rules.header", "<h:'Rules'>"),
    RULES_LINE("rules.line", "<body><line>"),
    RULES_FOOTER("rules.footer", "<accept_run><value>[I accept the rules]</accept_run>"),
    RULES_ACCEPTED("rules.accepted", "<tag:'RULES'> <body>Thank you. You may chat now."),
    RULES_NONE("rules.none", "<etag:'RULES'> <body>This server has no rules to accept."),
    MACRO_UNKNOWN("macro.unknown", "<etag:'MACRO'> <body>There is no macro <value><input><body>."),
    LOG_HEADER("log.header", "<h:'Chat log <page>'>"),
    LOG_ENTRY("log.entry", "<subtext><when> <dim><server>/<caps><channel></caps> <value><player><body>: <text>"),
    LOG_EMPTY("log.empty", "<tag:'LOG'> <body>No line matches."),
    AUDIT_HEADER("audit.header", "<h:'Staff actions <page>'>"),
    AUDIT_ENTRY("audit.entry", "<subtext><when> <value><staff><body> <action> <value><target><body> <subtext><detail>"),
    AUDIT_EMPTY("audit.empty", "<tag:'AUDIT'> <body>Nothing recorded yet."),
    SPY_COMMAND("spy.command", "<tag:'SPY'> <subtext><player>: <body><command>"),
    SPY_SIGN("spy.sign", "<tag:'SPY'> <subtext><player> wrote a sign: <body><text>"),
    SPY_BOOK("spy.book", "<tag:'SPY'> <subtext><player> wrote a book: <body><text>"),
    SPY_ANVIL("spy.anvil", "<tag:'SPY'> <subtext><player> named an item: <body><text>");

    private final String path;
    private final String defaultTemplate;

    StaffKeys(String path, String defaultTemplate) {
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
