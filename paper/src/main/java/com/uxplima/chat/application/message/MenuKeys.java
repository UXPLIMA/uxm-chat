package com.uxplima.chat.application.message;

import com.uxplima.uxmlib.text.message.MessageKey;

public enum MenuKeys implements MessageKey {
    MISSING(
            "menu.missing",
            "<etag:'ERROR'> <body>The window <value><menu><body> has no file. Ask your staff to put it back."),
    NOT_ALLOWED("menu.not-allowed", "<etag:'ERROR'> <body>You may not do that."),
    BUTTON_PREVIOUS("menu.button.previous", "<accent>← Previous page"),
    BUTTON_NEXT("menu.button.next", "<accent>→ Next page"),
    BUTTON_BACK("menu.button.back", "<accent>« Back"),
    LORE_DESCRIPTION("menu.lore.description", "Description"),
    LORE_DETAILS("menu.lore.details", "Details"),
    STATE_LABEL("menu.lore.state", "State"),
    STATE_ON("menu.state.on", "<good>on"),
    STATE_OFF("menu.state.off", "<bad>off"),
    ACTION_FLIP("menu.action.flip", "<cta>Click<subtext> to turn it on or off"),
    ACTION_CYCLE("menu.action.cycle", "<cta>Click<subtext> for the next one"),

    SETTINGS_TITLE("menu.settings.title", "Chat settings"),
    SETTINGS_CRUMB("menu.settings.crumb", "Setting"),
    SETTING_PUBLIC_CHAT("menu.settings.public-chat", "Public chat"),
    SETTING_PUBLIC_CHAT_TEXT("menu.settings.public-chat-text", "Read what players say in the channels."),
    SETTING_PRIVATE_MESSAGES("menu.settings.private-messages", "Private messages"),
    SETTING_PRIVATE_MESSAGES_TEXT("menu.settings.private-messages-text", "Let players message you."),
    SETTING_STRANGER_MESSAGES("menu.settings.stranger-messages", "Messages from strangers"),
    SETTING_STRANGER_MESSAGES_TEXT(
            "menu.settings.stranger-messages-text", "Off means only your friends may message you."),
    SETTING_MENTIONS("menu.settings.mentions", "Mentions"),
    SETTING_MENTIONS_TEXT("menu.settings.mentions-text", "Be told when somebody writes your name."),
    SETTING_SOUNDS("menu.settings.sounds", "Sounds"),
    SETTING_SOUNDS_TEXT("menu.settings.sounds-text", "Hear a sound for lines in your channels."),
    SETTING_JOIN_QUIT("menu.settings.join-quit", "Join and quit lines"),
    SETTING_JOIN_QUIT_TEXT("menu.settings.join-quit-text", "Read who comes and goes."),
    SETTING_DEATHS("menu.settings.deaths", "Death lines"),
    SETTING_DEATHS_TEXT("menu.settings.deaths-text", "Read how players die."),
    SETTING_ANNOUNCEMENTS("menu.settings.announcements", "Announcements"),
    SETTING_ANNOUNCEMENTS_TEXT("menu.settings.announcements-text", "Read what the server announces."),
    SETTING_BUBBLES("menu.settings.bubbles", "Chat bubbles"),
    SETTING_BUBBLES_TEXT("menu.settings.bubbles-text", "See and show words over heads."),
    SETTING_SPY("menu.settings.spy", "Spy"),
    SETTING_SPY_TEXT("menu.settings.spy-text", "Read the copies staff tools send you."),
    SETTING_MENTION_STYLE("menu.settings.mention-style", "How a mention tells you"),
    SETTING_MENTION_STYLE_TEXT(
            "menu.settings.mention-style-text", "A sound, a line over the hotbar, a title or a bar."),
    STYLE_SOUND("menu.style.sound", "sound"),
    STYLE_ACTIONBAR("menu.style.actionbar", "action bar"),
    STYLE_TITLE("menu.style.title", "title"),
    STYLE_BOSSBAR("menu.style.bossbar", "boss bar"),
    STYLE_NONE("menu.style.none", "nothing"),

    TAGS_TITLE("menu.tags.title", "Tags"),
    TAG_CATEGORY_CRUMB("menu.tags.category-crumb", "Category"),
    TAG_CATEGORY_TEXT("menu.tags.category-text", "Tags of one kind."),
    TAG_CATEGORY_COUNT("menu.tags.category-count", "Tags you hold"),
    TAG_CATEGORY_ACTION("menu.tags.category-action", "<cta>Click<subtext> to open"),
    TAG_CRUMB("menu.tags.crumb", "Tag"),
    TAG_TEXT("menu.tags.text", "Worn in front of your name in chat and in the tab list."),
    TAG_RARITY("menu.tags.rarity", "Rarity"),
    TAG_PRICE("menu.tags.price", "Price"),
    TAG_STATE_WORN("menu.tags.state-worn", "<good>worn"),
    TAG_STATE_HELD("menu.tags.state-held", "<good>held"),
    TAG_STATE_FOR_SALE("menu.tags.state-for-sale", "<accent>for sale"),
    TAG_STATE_LOCKED("menu.tags.state-locked", "<bad>locked"),
    TAG_STATE_PENDING("menu.tags.state-pending", "<accent>waiting for staff"),
    TAG_ACTION_WEAR("menu.tags.action-wear", "<cta>Click<subtext> to wear it\n<cta>Right click<subtext> to pin it"),
    TAG_ACTION_TAKE_OFF(
            "menu.tags.action-take-off", "<cta>Click<subtext> to take it off\n<cta>Right click<subtext> to pin it"),
    TAG_ACTION_BUY("menu.tags.action-buy", "<cta>Click<subtext> to buy it\n<cta>Right click<subtext> to pin it"),
    TAG_ACTION_LOCKED("menu.tags.action-locked", "You cannot wear this yet"),
    TAG_FAVOURITE("menu.tags.favourite", "<accent>pinned"),
    TAG_CLEAR("menu.tags.clear", "Take your tag off"),
    TAG_CLEAR_TEXT("menu.tags.clear-text", "Show no tag in front of your name."),

    COLOURS_TITLE("menu.colours.title", "Chat colour"),
    COLOUR_CRUMB("menu.colours.crumb", "Colour"),
    COLOUR_TEXT("menu.colours.text", "The colour of the words you type."),
    COLOUR_PREVIEW("menu.colours.preview", "Looks like"),
    COLOUR_STATE_WORN("menu.colours.state-worn", "<good>in use"),
    COLOUR_STATE_FREE("menu.colours.state-free", "<good>yours"),
    COLOUR_STATE_LOCKED("menu.colours.state-locked", "<bad>locked"),
    COLOUR_ACTION_PICK("menu.colours.action-pick", "<cta>Click<subtext> to use it"),
    COLOUR_ACTION_LOCKED("menu.colours.action-locked", "You cannot use this yet"),
    STYLE_CRUMB("menu.colours.style-crumb", "Style"),
    STYLE_TEXT("menu.colours.style-text", "A style over your colour."),
    STYLE_BOLD("menu.colours.style-bold", "Bold"),
    STYLE_ITALIC("menu.colours.style-italic", "Italic"),
    STYLE_UNDERLINED("menu.colours.style-underlined", "Underlined"),
    STYLE_STRIKETHROUGH("menu.colours.style-strikethrough", "Struck through"),
    STYLE_OBFUSCATED("menu.colours.style-obfuscated", "Scrambled"),
    COLOUR_CLEAR("menu.colours.clear", "Plain words"),
    COLOUR_CLEAR_TEXT("menu.colours.clear-text", "No colour and no style."),
    ACTION_CLEAR("menu.action.clear", "<cta>Click<subtext> to take it off"),

    FRIENDS_TITLE("menu.friends.title", "Friends"),
    FRIEND_CRUMB("menu.friends.crumb", "Friend"),
    FRIEND_SERVER("menu.friends.server", "On"),
    FRIEND_OFFLINE("menu.friends.offline", "<bad>offline"),
    FRIEND_PINNED("menu.friends.pinned", "<accent>pinned"),
    FRIEND_ACTION("menu.friends.action", "<cta>Click<subtext> to message them\n<cta>Right click<subtext> to pin them"),
    MESSAGE_PROMPT("menu.friends.message-prompt", "Type your message"),

    RECENT_TITLE("menu.recent.title", "Recent lines"),
    RECENT_CRUMB("menu.recent.crumb", "Line"),
    RECENT_FROM("menu.recent.from", "From"),
    RECENT_ACTION(
            "menu.recent.action", "<cta>Click<subtext> to answer in private\n<cta>Right click<subtext> to ignore them"),

    EMOJIS_TITLE("menu.emojis.title", "Emojis"),
    EMOJI_CRUMB("menu.emojis.crumb", "Emoji"),
    EMOJI_SHORTCUT("menu.emojis.shortcut", "Type"),
    EMOJI_ACTION("menu.emojis.action", "<cta>Click<subtext> to get it to copy"),
    EMOJI_COPY("menu.emojis.copy", "<tag:'EMOJI'> <copy><value>[<glyph> <shortcut>]</copy> <subtext>click to copy"),

    FRIENDS_EMPTY_TITLE("menu.friends.empty.title", "No friends yet"),
    FRIENDS_EMPTY_CRUMB("menu.friends.empty.crumb", "Friends"),
    FRIENDS_EMPTY_DESCRIPTION("menu.friends.empty.description", "A player you befriend shows up here."),
    RECENT_EMPTY_TITLE("menu.recent.empty.title", "Nothing to answer"),
    RECENT_EMPTY_CRUMB("menu.recent.empty.crumb", "Recent lines"),
    RECENT_EMPTY_DESCRIPTION("menu.recent.empty.description", "The last lines you read in chat\nshow up here."),
    EMOJIS_EMPTY_TITLE("menu.emojis.empty.title", "No emojis"),
    EMOJIS_EMPTY_CRUMB("menu.emojis.empty.crumb", "Emojis"),
    EMOJIS_EMPTY_DESCRIPTION("menu.emojis.empty.description", "This server gives you no emoji yet."),
    TAGS_EMPTY_TITLE("menu.tags.empty.title", "No tags here"),
    TAGS_EMPTY_CRUMB("menu.tags.empty.crumb", "Tags"),
    TAGS_EMPTY_DESCRIPTION("menu.tags.empty.description", "This category holds no tag\nyou can see."),
    TAG_CATEGORIES_EMPTY_TITLE("menu.tags.categories-empty.title", "No tags"),
    TAG_CATEGORIES_EMPTY_CRUMB("menu.tags.categories-empty.crumb", "Tags"),
    TAG_CATEGORIES_EMPTY_DESCRIPTION(
            "menu.tags.categories-empty.description", "This server has no tag\nyou can see yet."),
    EDITOR_EMPTY_TITLE("menu.editor.empty.title", "Nothing here yet"),
    EDITOR_EMPTY_CRUMB("menu.editor.empty.crumb", "Editing"),
    EDITOR_EMPTY_DESCRIPTION("menu.editor.empty.description", "Make the first one with the button\nin the corner.");

    private final String path;
    private final String defaultTemplate;

    MenuKeys(String path, String defaultTemplate) {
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
