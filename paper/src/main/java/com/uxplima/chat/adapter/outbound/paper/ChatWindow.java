package com.uxplima.chat.adapter.outbound.paper;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import net.kyori.adventure.text.Component;

import org.jspecify.annotations.Nullable;

final class ChatWindow {

    static final int CLIENT_HISTORY = 100;

    record Message(Object packet, @Nullable Component content) {

        Message {
            Objects.requireNonNull(packet, "packet");
        }
    }

    record Redraw(int blanks, List<Object> replay) {}

    private final Deque<Message> messages = new ArrayDeque<>();

    void record(Message message) {
        messages.addLast(Objects.requireNonNull(message, "message"));
        while (messages.size() > CLIENT_HISTORY) {
            messages.removeFirst();
        }
    }

    Optional<Redraw> without(List<Component> gone) {
        Message found = null;
        for (Iterator<Message> newest = messages.descendingIterator(); newest.hasNext(); ) {
            Message message = newest.next();
            if (message.content() != null && gone.contains(message.content())) {
                found = message;
                break;
            }
        }
        if (found == null) {
            return Optional.empty();
        }
        List<Object> replay = new ArrayList<>(messages.size() - 1);
        for (Message message : messages) {
            if (message != found) {
                replay.add(message.packet());
            }
        }
        messages.clear();
        return Optional.of(new Redraw(CLIENT_HISTORY - replay.size(), List.copyOf(replay)));
    }

    int size() {
        return messages.size();
    }
}
