package com.uxplima.chat.application.message;

import com.uxplima.uxmlib.text.message.MessageKey;

public enum ModerationKeys implements MessageKey {
    MUTED_YOU("mute.you", "<etag:'MUTE'> <body>You were muted for <value><caps><time></caps><body>. <subtext><reason>"),
    MUTED_YOU_FOREVER("mute.you-forever", "<etag:'MUTE'> <body>You were muted. <subtext><reason>"),
    UNMUTED_YOU("mute.unmuted-you", "<tag:'MUTE'> <body>You may speak again."),
    MUTE_DONE("mute.done", "<tag:'MUTE'> <value><player><body> is muted for <value><caps><time></caps><body>."),
    MUTE_DONE_FOREVER("mute.done-forever", "<tag:'MUTE'> <value><player><body> is muted."),
    UNMUTE_DONE("mute.unmute-done", "<tag:'MUTE'> <value><player><body> may speak again."),
    MUTE_NOT("mute.not", "<etag:'MUTE'> <value><player><body> is not muted."),
    MUTE_ELSEWHERE(
            "mute.elsewhere",
            "<etag:'MUTE'> <body>Mutes on this server belong to <value><plugin><body>; use its commands."),
    STAFF_MUTE(
            "staff.mute",
            "<tag:'MUTE'> <value><staff><body> muted <value><player><body> (<value><caps><time></caps><body>): <subtext><reason>"),
    STAFF_UNMUTE("staff.unmute", "<tag:'MUTE'> <value><staff><body> unmuted <value><player><body>."),
    STAFF_AI(
            "staff.ai",
            "<tag:'AI'> <value><player><body> in <value><caps><channel></caps><body>: <subtext><reason><body> <dim>(<text>)"),
    FOREVER("time.forever", "forever");

    private final String path;
    private final String defaultTemplate;

    ModerationKeys(String path, String defaultTemplate) {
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
