package com.uxplima.chat.application.staff;

import java.time.Clock;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.chat.application.Reply;
import com.uxplima.chat.application.message.StaffKeys;
import com.uxplima.chat.application.port.AuditStore;
import com.uxplima.chat.application.port.ChatLogStore;
import com.uxplima.uxmlib.text.Text;

public final class ChatLogView {

    private static final int PAGE = 10;

    private final ChatLogStore log;
    private final AuditStore audit;
    private final DateTimeFormatter when;

    public ChatLogView(ChatLogStore log, AuditStore audit, Clock clock) {
        this.log = Objects.requireNonNull(log, "log");
        this.audit = Objects.requireNonNull(audit, "audit");
        this.when = DateTimeFormatter.ofPattern("dd.MM HH:mm").withZone(clock.getZone());
    }

    public List<Reply> lines(Optional<UUID> sender, Optional<String> words, int page) {
        List<ChatLogStore.Entry> found = log.search(
                new ChatLogStore.Query(sender, Optional.empty(), words, Optional.empty(), Math.max(0, page - 1), PAGE));
        if (found.isEmpty()) {
            return List.of(Reply.of(StaffKeys.LOG_EMPTY));
        }
        List<Reply> out = new ArrayList<>();
        out.add(Reply.of(StaffKeys.LOG_HEADER, Text.placeholder("page", Integer.toString(page))));
        for (ChatLogStore.Entry entry : found) {
            out.add(Reply.of(
                    StaffKeys.LOG_ENTRY,
                    Text.placeholder("when", when.format(entry.at())),
                    Text.placeholder("server", entry.server()),
                    Text.placeholder("channel", entry.channel()),
                    Text.placeholder("player", entry.senderName()),
                    Text.placeholder("text", entry.text())));
        }
        return out;
    }

    public List<Reply> actions(Optional<String> target, int page) {
        List<AuditStore.Entry> found = audit.recent(target, Math.max(0, page - 1), PAGE);
        if (found.isEmpty()) {
            return List.of(Reply.of(StaffKeys.AUDIT_EMPTY));
        }
        List<Reply> out = new ArrayList<>();
        out.add(Reply.of(StaffKeys.AUDIT_HEADER, Text.placeholder("page", Integer.toString(page))));
        for (AuditStore.Entry entry : found) {
            out.add(Reply.of(
                    StaffKeys.AUDIT_ENTRY,
                    Text.placeholder("when", when.format(entry.at())),
                    Text.placeholder("staff", entry.staff()),
                    Text.placeholder("action", entry.action()),
                    Text.placeholder("target", entry.target()),
                    Text.placeholder("detail", entry.detail())));
        }
        return out;
    }
}
