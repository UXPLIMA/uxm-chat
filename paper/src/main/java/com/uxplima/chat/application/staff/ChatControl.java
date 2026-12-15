package com.uxplima.chat.application.staff;

import java.util.Map;
import java.util.Objects;

import net.kyori.adventure.text.Component;

import com.uxplima.chat.application.Permissions;
import com.uxplima.chat.application.Reply;
import com.uxplima.chat.application.chat.Backlog;
import com.uxplima.chat.application.chat.ReaderBuffer;
import com.uxplima.chat.application.message.StaffKeys;
import com.uxplima.chat.application.moderation.ChatLock;
import com.uxplima.chat.application.port.ChatScreens;
import com.uxplima.chat.application.port.Chatter;
import com.uxplima.chat.application.port.ControlBus;
import com.uxplima.chat.application.port.Online;
import com.uxplima.chat.domain.line.LineId;
import com.uxplima.uxmlib.text.Text;
import com.uxplima.uxmlib.text.message.Messages;

public final class ChatControl {

    public static final String KEEP = Permissions.BYPASS_CLEAR;
    public static final String DELETE = Permissions.STAFF_DELETE;

    private static final int CLEAR_LINES = 100;

    private final Online online;
    private final Messages messages;
    private final ChatLock lock;
    private final ReaderBuffer buffer;
    private final Backlog backlog;
    private final ControlBus bus;
    private final Audit audit;
    private final ChatScreens screens;

    public ChatControl(
            Online online,
            Messages messages,
            ChatLock lock,
            ReaderBuffer buffer,
            Backlog backlog,
            ControlBus bus,
            Audit audit,
            ChatScreens screens) {
        this.online = Objects.requireNonNull(online, "online");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.lock = Objects.requireNonNull(lock, "lock");
        this.buffer = Objects.requireNonNull(buffer, "buffer");
        this.backlog = Objects.requireNonNull(backlog, "backlog");
        this.bus = Objects.requireNonNull(bus, "bus");
        this.audit = Objects.requireNonNull(audit, "audit");
        this.screens = Objects.requireNonNull(screens, "screens");
    }

    public void broadcast(String staff, String text) {
        broadcastHere(text);
        bus.broadcast(text);
        audit.record(staff, "broadcast", "-", text);
    }

    public void broadcastHere(String text) {
        for (Chatter player : online.all()) {
            messages.send(player.audience(), StaffKeys.BROADCAST, Text.parsed("text", text));
        }
    }

    public void clear(String staff) {
        clearHere(staff);
        bus.cleared(staff);
        audit.record(staff, "clear", "-", "");
    }

    public void clearHere(String staff) {
        backlog.clear();
        for (Chatter player : online.all()) {
            if (player.hasPermission(KEEP)) {
                continue;
            }
            push(player);
            buffer.clear(player.id());
            messages.send(player.audience(), StaffKeys.CLEARED, Text.placeholder("staff", staff));
        }
    }

    public Reply clearSelf(Chatter player) {
        push(player);
        buffer.clear(player.id());
        return Reply.of(StaffKeys.CLEARED_SELF);
    }

    public void lock(String staff, boolean locked) {
        lockHere(staff, locked);
        bus.locked(locked, staff);
        audit.record(staff, locked ? "lock" : "unlock", "-", "");
    }

    public void lockHere(String staff, boolean locked) {
        lock.set(locked);
        for (Chatter player : online.all()) {
            if (locked) {
                messages.send(player.audience(), StaffKeys.LOCKED, Text.placeholder("staff", staff));
            } else {
                messages.send(player.audience(), StaffKeys.UNLOCKED);
            }
        }
    }

    public boolean locked() {
        return lock.locked();
    }

    public Reply delete(String staff, LineId id) {
        boolean here = deleteHere(id);
        bus.deleted(id.value());
        audit.record(staff, "delete", id.value().toString(), "");
        return Reply.of(here ? StaffKeys.LINE_DELETED : StaffKeys.LINE_NOT_FOUND);
    }

    public boolean deleteHere(LineId id) {
        backlog.forget(id);
        Map<java.util.UUID, ReaderBuffer.Removal> touched = buffer.remove(id);
        touched.forEach((reader, removal) -> online.byId(reader).ifPresent(player -> {
            if (screens.takeOut(reader, removal.gone())) {
                return;
            }
            push(player);
            removal.left().forEach(player.audience()::sendMessage);
        }));
        return !touched.isEmpty();
    }

    private static void push(Chatter player) {
        for (int line = 0; line < CLEAR_LINES; line++) {
            player.audience().sendMessage(Component.empty());
        }
    }
}
