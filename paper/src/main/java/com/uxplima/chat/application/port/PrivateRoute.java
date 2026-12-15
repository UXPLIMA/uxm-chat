package com.uxplima.chat.application.port;

import com.uxplima.chat.protocol.PrivateAnswer;
import com.uxplima.chat.protocol.PrivateMessage;

public interface PrivateRoute {

    void send(String server, PrivateMessage message);

    void answer(String server, PrivateAnswer answer);
}
