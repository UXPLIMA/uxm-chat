package com.uxplima.chat.application.message;

import com.uxplima.uxmlib.text.message.MessageKey;

public enum GameKeys implements MessageKey {
    UNSCRAMBLE("game.unscramble", "<tag:'GAME'> <body>Unscramble this word: <value><prompt>"),
    MATH("game.math", "<tag:'GAME'> <body>Solve: <value><prompt>"),
    TRIVIA("game.trivia", "<tag:'GAME'> <body><prompt>"),
    FIRST_TO_TYPE("game.first-to-type", "<tag:'GAME'> <body>First to type <value><prompt><body> wins."),
    REACTION("game.reaction", "<tag:'GAME'> <body>First to click wins: <answer_run><value>[CLICK]</answer_run>"),
    FILL_BLANK("game.fill-blank", "<tag:'GAME'> <body>Fill in the word: <value><prompt>"),
    REVERSED("game.reversed", "<tag:'GAME'> <body>Write this the right way round: <value><prompt>"),
    TIME("game.time", "<subtext>You have <caps><time></caps>."),
    WON(
            "game.won",
            "<tag:'GAME'> <value><player><body> won in <value><caps><time></caps><body>! The answer was <value><answer><body>."),
    WON_STREAK("game.won-streak", "<tag:'GAME'> <value><player><body> is on a streak of <value><streak><body>."),
    TIMEOUT("game.timeout", "<tag:'GAME'> <body>Nobody found it. The answer was <value><answer><body>."),
    LATE("game.late", "<etag:'GAME'> <body>That round is over."),
    TOP_HEADER("game.top-header", "<h:'Chat game winners'>"),
    TOP_ENTRY("game.top-entry", "<value><place>. <player> <body><wins> wins <subtext>(best streak <best>)"),
    TOP_EMPTY("game.top-empty", "<tag:'GAME'> <body>Nobody has won yet."),
    STARTED("game.started", "<tag:'GAME'> <body>A round of <value><caps><kind></caps><body> started."),
    UNKNOWN_KIND("game.unknown-kind", "<etag:'GAME'> <body>There is no game <value><input><body>.");

    private final String path;
    private final String defaultTemplate;

    GameKeys(String path, String defaultTemplate) {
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
