package com.uxplima.chat.application.chat;

import java.util.List;

import com.uxplima.chat.application.port.Chatter;

public interface LineObserver {

    void delivered(Prepared line, List<Chatter> readers, boolean local);
}
