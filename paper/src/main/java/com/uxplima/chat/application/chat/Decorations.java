package com.uxplima.chat.application.chat;

import java.util.Locale;
import java.util.function.Function;

import com.uxplima.chat.application.port.Chatter;
import com.uxplima.chat.application.text.Body;

public interface Decorations {

    Function<Locale, String> tag(Chatter speaker);

    Body colour(Chatter speaker, Body body);

    static Decorations none() {
        return new Decorations() {
            @Override
            public Function<Locale, String> tag(Chatter speaker) {
                return locale -> "";
            }

            @Override
            public Body colour(Chatter speaker, Body body) {
                return body;
            }
        };
    }
}
