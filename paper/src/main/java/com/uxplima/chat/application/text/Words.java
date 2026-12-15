package com.uxplima.chat.application.text;

import java.util.Locale;

@FunctionalInterface
public interface Words {

    String in(Locale locale, String text);

    static Words asWritten() {
        return (locale, text) -> text;
    }
}
