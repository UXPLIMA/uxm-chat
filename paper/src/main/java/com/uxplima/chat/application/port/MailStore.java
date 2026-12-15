package com.uxplima.chat.application.port;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import com.uxplima.chat.domain.social.Mail;

public interface MailStore {

    void send(Mail mail);

    List<Mail> inbox(UUID owner, int page, int pageSize);

    int unread(UUID owner);

    int count(UUID owner);

    int queued(UUID owner);

    List<Mail> takeQueued(UUID owner);

    void markRead(UUID owner);

    void delete(UUID owner, UUID mail);

    void clear(UUID owner);

    int sweep(Instant before);
}
