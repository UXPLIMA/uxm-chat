package com.uxplima.chat.application.social;

import com.uxplima.chat.application.chat.ChatService;
import com.uxplima.chat.application.port.Chatter;

@FunctionalInterface
public interface Screen {

    Screen NONE = (speaker, text, where) -> new ChatService.Screened(java.util.Optional.empty(), text);

    ChatService.Screened apply(Chatter speaker, String text, String where);
}
