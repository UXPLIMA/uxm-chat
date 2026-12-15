package com.uxplima.chat.application.port;

import java.util.Optional;

import com.uxplima.chat.application.text.Insert;

public interface TokenSource {

    Optional<Insert> render(String token, Chatter chatter, int start, int end, int index);
}
