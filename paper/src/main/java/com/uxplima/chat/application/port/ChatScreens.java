package com.uxplima.chat.application.port;

import java.util.List;
import java.util.UUID;

import net.kyori.adventure.text.Component;

public interface ChatScreens {

    boolean takeOut(UUID reader, List<Component> gone);

    static ChatScreens none() {
        return (reader, gone) -> false;
    }
}
