package com.uxplima.chat.application.port;

import java.util.List;

import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

public interface ChoiceMoments {

    enum Moment {
        TAG_SET,
        TAG_CLEARED,
        TAG_LAPSED,
        COLOUR_SET,
        COLOUR_CLEARED,
        COLOUR_LAPSED
    }

    void fire(Chatter player, Moment moment, List<TagResolver> values);

    static ChoiceMoments none() {
        return (player, moment, values) -> {};
    }
}
