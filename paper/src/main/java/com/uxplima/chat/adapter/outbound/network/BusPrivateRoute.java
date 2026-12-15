package com.uxplima.chat.adapter.outbound.network;

import java.util.Objects;

import com.uxplima.chat.application.port.PrivateRoute;
import com.uxplima.chat.application.social.PrivateMessages;
import com.uxplima.chat.protocol.PrivateAnswer;
import com.uxplima.chat.protocol.PrivateMessage;
import com.uxplima.chat.protocol.Topics;
import com.uxplima.uxmlib.scheduler.Scheduler;

public final class BusPrivateRoute implements PrivateRoute {

    private final Network network;

    public BusPrivateRoute(Network network) {
        this.network = Objects.requireNonNull(network, "network");
    }

    public void listen(PrivateMessages messages, Scheduler scheduler) {
        network.on(Topics.PRIVATE, frame -> {
            PrivateMessage message = PrivateMessage.decode(frame.payload());
            scheduler.async(() -> messages.receive(message, frame.origin()));
        });
        network.on(Topics.PRIVATE_ANSWER, frame -> {
            PrivateAnswer answer = PrivateAnswer.decode(frame.payload());
            scheduler.async(() -> messages.answered(answer));
        });
    }

    @Override
    public void send(String server, PrivateMessage message) {
        network.send(server, Topics.PRIVATE, message.encode());
    }

    @Override
    public void answer(String server, PrivateAnswer answer) {
        network.send(server, Topics.PRIVATE_ANSWER, answer.encode());
    }
}
