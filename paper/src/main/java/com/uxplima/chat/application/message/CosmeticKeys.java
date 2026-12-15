package com.uxplima.chat.application.message;

import com.uxplima.uxmlib.text.message.MessageKey;

public enum CosmeticKeys implements MessageKey {
    TAG_WORN("tag.worn", "<tag:'TAG'> <body>You now wear <reset><tag><body>."),
    TAG_CLEARED("tag.cleared", "<tag:'TAG'> <body>You no longer wear a tag."),
    TAG_LAPSED("tag.lapsed", "<tag:'TAG'> <body>You no longer hold <reset><tag><body>, so it came off."),
    TAG_UNKNOWN("tag.unknown", "<etag:'TAG'> <body>There is no tag <value><input><body>."),
    TAG_LOCKED("tag.locked", "<etag:'TAG'> <body>You do not hold <reset><tag><body>."),
    TAG_VARIANT_LOCKED(
            "tag.variant-locked", "<etag:'TAG'> <body>You do not hold that colouring of <reset><tag><body>."),
    TAG_BOUGHT("tag.bought", "<tag:'TAG'> <body>You bought <reset><tag><body> for <value><caps><price></caps><body>."),
    TAG_ALREADY("tag.already", "<etag:'TAG'> <body>You already hold <reset><tag><body>."),
    TAG_NOT_FOR_SALE("tag.not-for-sale", "<etag:'TAG'> <reset><tag><body> is not for sale."),
    TAG_TOO_POOR("tag.too-poor", "<etag:'TAG'> <body>You cannot pay <value><caps><price></caps><body>."),
    TAG_CONDITIONS("tag.conditions", "<etag:'TAG'> <body>You do not meet what <reset><tag><body> asks for."),
    TAG_NO_CURRENCY("tag.no-currency", "<etag:'TAG'> <body>That currency is not available right now."),
    TAG_FAVOURITE("tag.favourite", "<tag:'TAG'> <reset><tag><body> is a favourite now."),
    TAG_UNFAVOURITE("tag.unfavourite", "<tag:'TAG'> <reset><tag><body> is no longer a favourite."),
    TAG_GIVEN("tag.given", "<tag:'TAG'> <value><player><body> now holds <reset><tag><body>."),
    TAG_TAKEN("tag.taken", "<tag:'TAG'> <value><player><body> no longer holds <reset><tag><body>."),
    TAG_LIST_HEADER("tag.list-header", "<h:'Tags'>"),
    TAG_LIST_ENTRY("tag.list-entry", "<value><id><body> <reset><tag> <subtext><caps><state></caps>"),
    TAG_STATE_WORN("tag.state-worn", "worn"),
    TAG_STATE_HELD("tag.state-held", "held"),
    TAG_STATE_PRICE("tag.state-price", "<caps><price></caps>"),
    TAG_STATE_LOCKED("tag.state-locked", "locked"),
    TAG_SEARCH_NONE("tag.search-none", "<etag:'TAG'> <body>No tag matches <value><input><body>."),
    TAG_MADE("tag.made", "<tag:'TAG'> <body>Your tag <reset><tag><body> is saved."),
    TAG_MADE_PENDING(
            "tag.made-pending", "<tag:'TAG'> <body>Your tag <reset><tag><body> waits for staff to approve it."),
    TAG_MADE_TOO_LONG("tag.made-too-long", "<etag:'TAG'> <body>A tag is at most <value><max><body> letters."),
    TAG_BUYING("tag.buying", "<etag:'TAG'> <body>Your last purchase is still going through."),
    TAG_MADE_FILTERED("tag.made-filtered", "<etag:'TAG'> <body>That tag holds words the chat does not allow."),
    TAG_MADE_LIMIT("tag.made-limit", "<etag:'TAG'> <body>You made <value><max><body> tags, the most you may."),
    TAG_MADE_TAKEN("tag.made-taken", "<etag:'TAG'> <body>A tag called <value><input><body> exists already."),
    TAG_APPROVED("tag.approved", "<tag:'TAG'> <body>The tag <reset><tag><body> is approved."),
    TAG_DENIED("tag.denied", "<tag:'TAG'> <body>The tag <reset><tag><body> was turned down."),
    TAG_PENDING_HEADER("tag.pending-header", "<h:'Tags waiting'>"),
    TAG_PENDING_ENTRY("tag.pending-entry", "<value><id><body> by <value><player><body>: <reset><tag>"),
    STAFF_TAG_PENDING(
            "staff.tag-pending", "<tag:'TAG'> <value><player><body> made the tag <value><id><body>; it waits."),

    COLOUR_SET("colour.set", "<tag:'COLOUR'> <body>Your words look like this now: <reset><sample>"),
    COLOUR_CLEARED("colour.cleared", "<tag:'COLOUR'> <body>Your words are plain again."),
    COLOUR_LAPSED("colour.lapsed", "<tag:'COLOUR'> <body>You can no longer use your chat colour, so it came off."),
    COLOUR_UNKNOWN("colour.unknown", "<etag:'COLOUR'> <body>There is no colour <value><input><body>."),
    COLOUR_LOCKED("colour.locked", "<etag:'COLOUR'> <body>You may not use <value><input><body>."),
    COLOUR_MODIFIER_ON("colour.modifier-on", "<tag:'COLOUR'> <value><caps><modifier></caps><body> is on."),
    COLOUR_MODIFIER_OFF("colour.modifier-off", "<tag:'COLOUR'> <value><caps><modifier></caps><body> is off."),
    COLOUR_SAMPLE("colour.sample", "This is how your words look"),
    COLOUR_LIST_HEADER("colour.list-header", "<h:'Colours'>"),
    COLOUR_LIST_ENTRY("colour.list-entry", "<value><id><body> <reset><sample>");

    private final String path;
    private final String defaultTemplate;

    CosmeticKeys(String path, String defaultTemplate) {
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
