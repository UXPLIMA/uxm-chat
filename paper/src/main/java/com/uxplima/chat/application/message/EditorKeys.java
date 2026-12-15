package com.uxplima.chat.application.message;

import com.uxplima.uxmlib.text.message.MessageKey;

public enum EditorKeys implements MessageKey {
    TITLE_CHANNELS("menu.editor.title-channels", "Channel editor"),
    TITLE_TAGS("menu.editor.title-tags", "Tag editor"),
    TITLE_BUNDLES("menu.editor.title-bundles", "Announcement editor"),
    TITLE_ANNOUNCEMENTS("menu.editor.title-announcements", "Announcements, one by one"),
    CRUMB("menu.editor.crumb", "Editing"),
    ROW_CRUMB("menu.editor.row-crumb", "Entry"),
    DESCRIPTION("menu.editor.description", "Every field on a button; each change reaches every server."),
    VALUE("menu.editor.value", "<value>"),
    ACTION("menu.editor.action", "<cta>Click<subtext> to change it"),
    ACTION_EDIT("menu.editor.action-edit", "<cta>Click<subtext> to edit it"),
    ID_LABEL("menu.editor.id-label", "Id"),
    NEW("menu.editor.new", "<accent>Make a new one"),
    NEW_PROMPT("menu.editor.new-prompt", "Type the id of the new one"),
    TEXT_PROMPT("menu.editor.text-prompt", "Type the new value"),
    DELETE("menu.editor.delete", "<bad>Delete it"),
    DELETE_CONFIRM("menu.editor.delete-confirm", "Delete it?"),
    YES("menu.editor.yes", "yes"),
    NO("menu.editor.no", "no"),
    LIST_TITLE("menu.editor.list.title", "Lines"),
    LIST_ENTRY("menu.editor.list.entry", "<value><line>"),
    LIST_HINTS(
            "menu.editor.list.hints",
            "<cta>Shift left click<subtext> to write it again<newline><cta>Shift right click<subtext> to take it out<newline><cta>Left click<subtext> to move it up<newline><cta>Right click<subtext> to move it down"),
    LIST_ADD("menu.editor.list.add", "<accent>Add a line"),
    LIST_ADD_PROMPT("menu.editor.list.add-prompt", "Type the line to add"),
    LIST_EDIT_PROMPT("menu.editor.list.edit-prompt", "Type the line again"),
    LIST_REMOVE_CONFIRM("menu.editor.list.remove-confirm", "Take this line out?"),
    LIST_EMPTY("menu.editor.list.empty", "nothing yet"),
    ACTION_LIST("menu.editor.action-list", "<cta>Click<subtext> to open the list"),
    BAD_ID("editor.bad-id", "<etag:'EDITOR'> <value><input><body> is not an id: a-z, 0-9, _ and -, up to 32."),
    BAD_VALUE("editor.bad-value", "<etag:'EDITOR'> <body>That value does not fit: <subtext><reason>"),
    EXISTS("editor.exists", "<etag:'EDITOR'> <value><input><body> exists already."),
    CREATED("editor.created", "<tag:'EDITOR'> <value><input><body> is made."),
    DELETED("editor.deleted", "<tag:'EDITOR'> <value><input><body> is deleted."),

    CHANNEL_DISPLAY("menu.editor.channel.display", "The name players read, MiniMessage"),
    CHANNEL_KIND("menu.editor.channel.kind", "Who hears it: everyone, players near, or one world"),
    CHANNEL_SCOPE("menu.editor.channel.scope", "This server or the whole network"),
    CHANNEL_SHORTCUT("menu.editor.channel.shortcut", "The command that speaks in it, such as g"),
    CHANNEL_MARKER("menu.editor.channel.marker", "The sign in front of a line that sends it here, such as !"),
    CHANNEL_RADIUS("menu.editor.channel.radius", "How far a local line is heard, in blocks"),
    CHANNEL_SEND("menu.editor.channel.send", "The permission to speak in it"),
    CHANNEL_READ("menu.editor.channel.read", "The permission to hear it"),
    CHANNEL_LENGTH("menu.editor.channel.length", "The longest line, zero for the chat's own"),
    CHANNEL_SLOWMODE("menu.editor.channel.slowmode", "Seconds between two lines of one player"),
    CHANNEL_AUTO_JOIN("menu.editor.channel.auto-join", "Whether every player hears it from the start"),
    CHANNEL_SOUND("menu.editor.channel.sound", "The sound a line plays, empty for none"),
    CHANNEL_FORMAT("menu.editor.channel.format", "The format of its lines, from formats.conf"),
    CHANNEL_STAFF_LISTEN("menu.editor.channel.staff-listen", "Whether staff hear it without joining"),
    CHANNEL_LOCKED("menu.editor.channel.locked", "Whether only staff may speak in it"),

    TAG_DISPLAY("menu.editor.tag.display", "What the tag shows, MiniMessage"),
    TAG_CATEGORY("menu.editor.tag.category", "The category it is filed under"),
    TAG_ICON("menu.editor.tag.icon", "The material the menus draw it with"),
    TAG_ORDER("menu.editor.tag.order", "Where it sits, lowest first"),
    TAG_PERMISSION("menu.editor.tag.permission", "The permission that grants it, empty for none"),
    TAG_RARITY("menu.editor.tag.rarity", "Its rarity, from tags.conf"),
    TAG_HIDDEN("menu.editor.tag.hidden", "Whether players who lack it do not see it"),
    TAG_FRAMES("menu.editor.tag.frames", "More frames for an animated tag"),
    TAG_PRICE_CURRENCY("menu.editor.tag.price-currency", "The currency it is sold for, empty for not sold"),
    TAG_PRICE_AMOUNT("menu.editor.tag.price-amount", "What it costs"),
    TAG_CONDITIONS("menu.editor.tag.conditions", "What a buyer must pass"),
    TAG_ON_SUCCESS("menu.editor.tag.on-success", "Actions after a purchase"),

    BUNDLE_INTERVAL("menu.editor.bundle.interval", "Seconds between two announcements"),
    BUNDLE_RANDOM("menu.editor.bundle.random", "Whether it picks at random rather than in order"),
    BUNDLE_FROM("menu.editor.bundle.from", "The time it starts each day, such as 18:00, empty for all day"),
    BUNDLE_UNTIL("menu.editor.bundle.until", "The time it stops each day"),
    BUNDLE_LINES("menu.editor.bundle.lines", "The announcements, one line each"),

    ANNOUNCEMENT_LINES("menu.editor.announcement.lines", "Its lines; chat shows them all"),
    ANNOUNCEMENT_ENABLED("menu.editor.announcement.enabled", "Whether it is said at all"),
    ANNOUNCEMENT_CENTRED("menu.editor.announcement.centred", "Whether its chat lines sit in the middle"),
    ANNOUNCEMENT_SURFACES(
            "menu.editor.announcement.surfaces", "Where it shows: chat, action-bar, title, boss-bar, sound"),
    ANNOUNCEMENT_SOUND("menu.editor.announcement.sound", "The sound, such as minecraft:block.note_block.bell"),
    ANNOUNCEMENT_CONDITION("menu.editor.announcement.condition", "Who hears it, such as permission:vip && world:hub"),
    ANNOUNCEMENT_PERMISSION("menu.editor.announcement.permission", "The permission a player needs, empty for all"),
    ANNOUNCEMENT_WORLDS("menu.editor.announcement.worlds", "The worlds it is heard in, none for all"),
    ANNOUNCEMENT_MIN_ONLINE("menu.editor.announcement.min-online", "How many players must be on"),
    ANNOUNCEMENT_MIN_PLAYTIME("menu.editor.announcement.min-playtime", "Minutes a player must have played"),
    ANNOUNCEMENT_ONCE("menu.editor.announcement.once", "Whether a player hears it once per visit");

    private final String path;
    private final String defaultTemplate;

    EditorKeys(String path, String defaultTemplate) {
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
