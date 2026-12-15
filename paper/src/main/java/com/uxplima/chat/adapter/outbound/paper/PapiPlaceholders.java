package com.uxplima.chat.adapter.outbound.paper;

import com.uxplima.chat.application.port.Chatter;
import com.uxplima.chat.application.port.ServerPlaceholders;
import com.uxplima.uxmlib.hook.PlaceholderApi;

public final class PapiPlaceholders implements ServerPlaceholders {

    @Override
    public String apply(Chatter chatter, String text) {
        if (text.indexOf('%') < 0 || !(chatter instanceof PaperChatter paper) || !PlaceholderApi.isAvailable()) {
            return text;
        }
        return PlaceholderApi.apply(paper.player(), text);
    }
}
