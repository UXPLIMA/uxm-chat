package com.uxplima.chat.application;

public final class Permissions {

    public static final String ADMIN_DOCTOR = "uxmchat.admin.doctor";

    public static final String ADMIN_LANGUAGE = "uxmchat.admin.language";

    public static final String ADMIN_RELOAD = "uxmchat.admin.reload";

    public static final String ADMIN_VERSION = "uxmchat.admin.version";

    public static final String AUDIT = "uxmchat.audit";

    public static final String BOSSBAR = "uxmchat.bossbar";

    public static final String BROADCAST = "uxmchat.broadcast";

    public static final String BYPASS_AI = "uxmchat.bypass.ai";

    public static final String BYPASS_CHANNEL_LOCK = "uxmchat.bypass.channel-lock";

    public static final String BYPASS_CLEAR = "uxmchat.bypass.clear";

    public static final String BYPASS_FILTER = "uxmchat.bypass.filter";

    public static final String BYPASS_LENGTH = "uxmchat.bypass.length";

    public static final String BYPASS_LOCK = "uxmchat.bypass.lock";

    public static final String BYPASS_MAIL_CAP = "uxmchat.bypass.mail-cap";

    public static final String BYPASS_PM_COOLDOWN = "uxmchat.bypass.pm-cooldown";

    public static final String BYPASS_PM_TOGGLE = "uxmchat.bypass.pm-toggle";

    public static final String BYPASS_RULES = "uxmchat.bypass.rules";

    public static final String BYPASS_SLOWMODE = "uxmchat.bypass.slowmode";

    public static final String CHANNEL_FORCE = "uxmchat.channel.force";

    public static final String CHANNEL_KICK = "uxmchat.channel.kick";

    public static final String CHANNEL_LOCK = "uxmchat.channel.lock";

    public static final String CHANNEL_SLOWMODE = "uxmchat.channel.slowmode";

    public static final String CHANNEL_USE = "uxmchat.channel.use";

    public static final String CHATGAME = "uxmchat.chatgame";

    public static final String CHATGAME_START = "uxmchat.chatgame.start";

    public static final String CHATLOCK = "uxmchat.chatlock";

    public static final String CHATLOG = "uxmchat.chatlog";

    public static final String CLEARCHAT = "uxmchat.clearchat";

    public static final String CLEARCHAT_SELF = "uxmchat.clearchat.self";

    public static final String COLOUR = "uxmchat.colour";

    public static final String COLOUR_HEX = "uxmchat.colour.hex";

    public static final String COLOUR_NAMED = "uxmchat.colour.named";

    public static final String EDITOR_ACTIONS = "uxmchat.editor.actions";

    public static final String EDITOR_ANNOUNCEMENTS = "uxmchat.editor.announcements";

    public static final String EDITOR_CHANNELS = "uxmchat.editor.channels";

    public static final String EDITOR_TAGS = "uxmchat.editor.tags";

    public static final String EMOJI = "uxmchat.emoji";

    public static final String FORMAT_COLOUR = "uxmchat.format.colour";

    public static final String FORMAT_DECORATION = "uxmchat.format.decoration";

    public static final String FORMAT_HEX = "uxmchat.format.hex";

    public static final String FORMAT_MAGIC = "uxmchat.format.magic";

    public static final String FRIEND = "uxmchat.friend";

    public static final String HELPOP = "uxmchat.helpop";

    public static final String IGNORE = "uxmchat.ignore";

    public static final String LANGUAGE = "uxmchat.language";

    public static final String MACRO = "uxmchat.macro";

    public static final String MAIL = "uxmchat.mail";

    public static final String MAIL_SEND = "uxmchat.mail.send";

    public static final String ME = "uxmchat.me";

    public static final String MENTION_EVERYONE = "uxmchat.mention.everyone";

    public static final String MENTION_HERE = "uxmchat.mention.here";

    public static final String MSG = "uxmchat.msg";

    public static final String MSG_CONVERSATION = "uxmchat.msg.conversation";

    public static final String MUTE = "uxmchat.mute";

    public static final String NICK = "uxmchat.nick";

    public static final String NICK_OTHERS = "uxmchat.nick.others";

    public static final String NICK_REALNAME = "uxmchat.nick.realname";

    public static final String POLL = "uxmchat.poll";

    public static final String QUICKREPLY = "uxmchat.quickreply";

    public static final String QUOTE = "uxmchat.quote";

    public static final String RECENT = "uxmchat.recent";

    public static final String RULES = "uxmchat.rules";

    public static final String SEE_VANISHED = "uxmchat.see-vanished";

    public static final String SETTINGS = "uxmchat.settings";

    public static final String SNAPSHOT_VIEW = "uxmchat.snapshot.view";

    public static final String SPY_COMMAND = "uxmchat.spy.command";

    public static final String SPY_PM = "uxmchat.spy.pm";

    public static final String SPY_SURFACE = "uxmchat.spy.surface";

    public static final String STAFF = "uxmchat.staff";

    public static final String STAFF_DELETE = "uxmchat.staff.delete";

    public static final String STAFF_FILTER = "uxmchat.staff.filter";

    public static final String STAFF_HELPOP = "uxmchat.staff.helpop";

    public static final String STAFF_LISTEN = "uxmchat.staff.listen";

    public static final String STAFF_MUTE = "uxmchat.staff.mute";

    public static final String STAFF_TAGS = "uxmchat.staff.tags";

    public static final String STAFFLIST = "uxmchat.stafflist";

    public static final String STAFFLIST_VANISHED = "uxmchat.stafflist.vanished";

    public static final String TAG = "uxmchat.tag";

    public static final String TAG_BUY = "uxmchat.tag.buy";

    public static final String TAG_GIVE = "uxmchat.tag.give";

    public static final String TAG_MAKE = "uxmchat.tag.make";

    public static final String UNIGNORABLE = "uxmchat.unignorable";

    public static final String VOTE = "uxmchat.vote";

    public static final String SPY_FAMILY = "uxmchat.spy.";

    public static final String TAG_FAMILY = "uxmchat.tag.";

    private Permissions() {}

    public static String colourStyle(String tag) {
        return "uxmchat.colour.style." + tag;
    }

    public static String colourPreset(String id) {
        return "uxmchat.colour.preset." + id;
    }

    public static String tagVariant(String id, String variant) {
        return TAG_FAMILY + id + "." + variant;
    }
}
