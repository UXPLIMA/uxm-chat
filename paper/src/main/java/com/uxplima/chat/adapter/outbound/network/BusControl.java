package com.uxplima.chat.adapter.outbound.network;

import java.util.Objects;
import java.util.UUID;

import com.uxplima.chat.application.port.ControlBus;
import com.uxplima.chat.application.staff.ChatControl;
import com.uxplima.chat.domain.line.LineId;
import com.uxplima.chat.protocol.SimpleMessage;
import com.uxplima.chat.protocol.Topics;
import com.uxplima.uxmlib.scheduler.Scheduler;

public final class BusControl implements ControlBus {

    private final Network network;

    public BusControl(Network network) {
        this.network = Objects.requireNonNull(network, "network");
    }

    public void listen(ChatControl control, Scheduler scheduler) {
        network.on(Topics.BROADCAST, frame -> {
            SimpleMessage message = SimpleMessage.decode(frame.payload());
            if (message.kind().equals("line")) {
                scheduler.async(() -> control.broadcastHere(message.text()));
            }
        });
        network.on(Topics.CONTROL, frame -> {
            SimpleMessage message = SimpleMessage.decode(frame.payload());
            switch (message.kind()) {
                case "clear" -> scheduler.async(() -> control.clearHere(message.subject()));
                case "lock" -> scheduler.async(() -> control.lockHere(message.subject(), true));
                case "unlock" -> scheduler.async(() -> control.lockHere(message.subject(), false));
                default -> {}
            }
        });
        network.on(Topics.DELETE, frame -> {
            SimpleMessage message = SimpleMessage.decode(frame.payload());
            LineId id = new LineId(UUID.fromString(message.subject()));
            scheduler.async(() -> control.deleteHere(id));
        });
    }

    @Override
    public void broadcast(String text) {
        network.publish(Topics.BROADCAST, new SimpleMessage("line", "", text, ""));
    }

    @Override
    public void cleared(String staff) {
        network.publish(Topics.CONTROL, new SimpleMessage("clear", staff, "", ""));
    }

    @Override
    public void locked(boolean locked, String staff) {
        network.publish(Topics.CONTROL, new SimpleMessage(locked ? "lock" : "unlock", staff, "", ""));
    }

    @Override
    public void deleted(UUID lineId) {
        network.publish(Topics.DELETE, new SimpleMessage("line", lineId.toString(), "", ""));
    }
}
