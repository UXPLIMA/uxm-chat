package com.uxplima.chat.application.port;

import com.uxplima.chat.protocol.LineMessage;

public interface LinePublisher {

    void publish(LineMessage line);

    static LinePublisher none() {
        return line -> {};
    }
}
