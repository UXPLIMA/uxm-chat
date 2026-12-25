package com.uxplima.chat.application.message;

import com.uxplima.uxmlib.text.message.MessageKey;

public enum Keys implements MessageKey {
    USAGE("admin.usage", "<tag:'CHAT'> <body>Add <value>help<body> after this command to see everything it does."),
    VERSION("admin.version", "<tag:'CHAT'> <body>uxmChat <value><version>"),
    RELOADED("admin.reloaded", "<tag:'CHAT'> <body>The configuration is loaded again, in <value><ms><body> ms."),
    RELOAD_FAILED("admin.reload-failed", "<etag:'ERROR'> <body>The reload failed. The console holds the reason."),

    ANNOUNCEMENTS_HEADER(
            "announcements.header", "<tag:'CHAT'> <body>Announcements, as <value>bundle/id<body>: <value><count>"),
    ANNOUNCEMENTS_ENTRY_ON("announcements.entry-on", "<dim>- <value><id> <subtext><caps><surfaces></caps>"),
    ANNOUNCEMENTS_ENTRY_OFF("announcements.entry-off", "<dim>- <subtext><id> <caps><surfaces></caps> <bad>off"),
    ANNOUNCEMENTS_EMPTY("announcements.empty", "<tag:'CHAT'> <body>There is no announcement yet."),
    ANNOUNCEMENTS_UNKNOWN(
            "announcements.unknown",
            "<etag:'ERROR'> <body>There is no announcement <value><id><body>. Write it as <value>bundle/id<body>."),
    ANNOUNCEMENTS_SAID("announcements.said", "<tag:'CHAT'> <body><value><id><body> is said to everyone who hears it."),

    LANGUAGE_CURRENT("language.current", "<tag:'CHAT'> <body>You read this in <value><caps><language></caps><body>."),
    LANGUAGE_CHOICES(
            "language.choices", "<tag:'CHAT'> <body>You may read it in <value><caps><languages></caps><body>."),
    LANGUAGE_CHANGED(
            "language.changed", "<tag:'CHAT'> <body>You now read this in <value><caps><language></caps><body>."),
    LANGUAGE_ALREADY(
            "language.already", "<tag:'CHAT'> <body>You already read this in <value><caps><language></caps><body>."),
    LANGUAGE_RESET("language.reset", "<tag:'CHAT'> <body>You no longer have a language of your own."),
    LANGUAGE_SEPARATOR("language.separator", "<dim>, "),
    LANGUAGE_UNKNOWN(
            "language.unknown",
            "<etag:'ERROR'> <body>This server has no <value><input><body>. It has <value><caps><languages></caps><body>."),
    LANGUAGE_FORCED(
            "language.forced",
            "<etag:'ERROR'> <body>This server reads one language, and it is <value><caps><language></caps><body>."),
    LANGUAGE_SET_PLAYER(
            "language.set-player",
            "<tag:'CHAT'> <value><player><body> now reads <value><caps><language></caps><body>."),
    LANGUAGE_SET_PLAYER_AWAY(
            "language.set-player-away",
            "<tag:'CHAT'> <value><player><body> is away and reads <value><caps><language></caps><body> from their next join."),
    LANGUAGE_RESET_PLAYER(
            "language.reset-player", "<tag:'CHAT'> <value><player><body> no longer has a language of their own."),
    LANGUAGE_RESET_PLAYER_AWAY(
            "language.reset-player-away",
            "<tag:'CHAT'> <value><player><body> is away, and their language is cleared at their next join."),
    LANGUAGE_FORCED_ANYWAY(
            "language.forced-anyway",
            "<tag:'CHAT'> <body>It is kept, and everyone reads <value><caps><language></caps><body> while that is forced."),
    LANGUAGE_UNKNOWN_PLAYER(
            "language.unknown-player", "<etag:'ERROR'> <body>Nobody called <value><input><body> has played here."),

    COMMAND_NO_PERMISSION("command.no-permission", "<etag:'ERROR'> <body>You do not have permission to do that."),

    COMMAND_PLAYER_ONLY("command.player-only", "<etag:'ERROR'> <body>Only a player can run this command."),
    COMMAND_INVALID_VALUE(
            "command.invalid-value",
            "<etag:'ERROR'> <body><value><input><body> is not a valid <value><argument><body>."),
    COMMAND_INVALID_VALUE_WHY(
            "command.invalid-value-why",
            "<etag:'ERROR'> <body><value><input><body> is not a valid <value><argument><body>: <subtext><reason>"),
    COMMAND_NOT_ONE_OF(
            "command.not-one-of",
            "<etag:'ERROR'> <body><value><input><body> is not a valid <value><argument><body>. Try one of <value><allowed><body>."),
    COMMAND_INVALID_ARGUMENT("command.invalid-argument", "<etag:'ERROR'> <body><detail>"),
    COMMAND_BAD_ARGUMENT("command.bad-argument", "<etag:'ERROR'> <body>That argument is not valid."),
    COMMAND_INTERNAL_ERROR(
            "command.internal-error",
            "<etag:'ERROR'> <body>Something went wrong while running this command. The console holds the reason."),
    COMMAND_ON_COOLDOWN(
            "command.on-cooldown",
            "<etag:'ERROR'> <body>Wait <value><caps><time></caps><body> before you use this again."),
    COMMAND_USAGE_HEADER("command.usage-header", "<h:'Usage'>"),
    COMMAND_HELP_HEADER(
            "command.help-header", "<h:'Help'> <dim>/<value><command> <dim>(<value><page><dim>/<value><pages><dim>)"),
    COMMAND_HELP_ENTRY("command.help-entry", "<value>/<command><dim><arguments> • <subtext><description>"),
    COMMAND_HELP_ENTRY_BARE("command.help-entry-bare", "<value>/<command><dim><arguments>"),
    COMMAND_HELP_FILL_HINT("command.help-fill-hint", "<subtext>Click to write this command."),
    COMMAND_HELP_PAGE_HINT("command.help-page-hint", "<subtext>Page <value><page>"),
    COMMAND_HELP_PREVIOUS("command.help-previous", "<value>« previous"),
    COMMAND_HELP_NEXT("command.help-next", "<value>next »"),

    DOCTOR_HEADER("admin.doctor.header", "<h:'How this plugin is'>"),
    DOCTOR_OK("admin.doctor.ok", "<good>ok<body>  <value><check><body>: <subtext><said>"),
    DOCTOR_WARN("admin.doctor.warn", "<warn>warn<body>  <value><check><body>: <subtext><said>"),
    DOCTOR_FAIL("admin.doctor.fail", "<bad>fail<body>  <value><check><body>: <subtext><said>"),
    DOCTOR_WELL("admin.doctor.well", "<tag:'CHAT'> <body>Everything answered."),
    DOCTOR_UNWELL(
            "admin.doctor.unwell",
            "<etag:'ERROR'> <body>Something is wrong above. The console carries the whole of it."),
    DOCTOR_CHECK_CONTENT("admin.doctor.check.content", "content"),
    DOCTOR_CONTENT_NONE("admin.doctor.content.none", "no channel was read, so the chat has no channels"),
    DOCTOR_CONTENT_READ("admin.doctor.content.read", "<count> read");
    public static final String DOCTOR_CHECKS = "admin.doctor.check";

    private final String path;
    private final String defaultTemplate;

    Keys(String path, String defaultTemplate) {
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
