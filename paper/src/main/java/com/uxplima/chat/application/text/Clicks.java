package com.uxplima.chat.application.text;

import java.util.Objects;

import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.minimessage.tag.Tag;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

public final class Clicks {

    public static final String SUFFIX = "_run";

    private Clicks() {}

    public static TagResolver run(String name, String command) {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(command, "command");
        return TagResolver.resolver(name, Tag.styling(ClickEvent.runCommand(command)));
    }
}
