package com.uxplima.chat.application.moderation;

import java.time.Duration;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.chat.application.Permissions;
import com.uxplima.chat.application.Reply;
import com.uxplima.chat.application.chat.Durations;
import com.uxplima.chat.application.message.ModerationKeys;
import com.uxplima.chat.application.message.SocialKeys;
import com.uxplima.chat.application.port.NameIndex;
import com.uxplima.chat.application.port.PlayerNotices;
import com.uxplima.chat.application.port.StaffNotifier;
import com.uxplima.chat.domain.account.NameRecord;
import com.uxplima.uxmlib.text.Text;

public final class MuteService {

    public static final String STAFF = Permissions.STAFF_MUTE;

    private final Mutes mutes;
    private final NameIndex names;
    private final PlayerNotices notices;
    private final StaffNotifier staff;

    public MuteService(Mutes mutes, NameIndex names, PlayerNotices notices, StaffNotifier staff) {
        this.mutes = Objects.requireNonNull(mutes, "mutes");
        this.names = Objects.requireNonNull(names, "names");
        this.notices = Objects.requireNonNull(notices, "notices");
        this.staff = Objects.requireNonNull(staff, "staff");
    }

    public Reply mute(String actor, String targetName, Duration length, String reason) {
        Optional<Reply> elsewhere = elsewhere();
        if (elsewhere.isPresent()) {
            return elsewhere.get();
        }
        Optional<NameRecord> target = names.byName(targetName);
        if (target.isEmpty()) {
            return Reply.of(SocialKeys.PM_NEVER_PLAYED, Text.placeholder("input", targetName));
        }
        NameRecord record = target.get();
        mutes.active().mute(record.id(), length, reason);
        String time = length.isZero() ? "" : Durations.of(length);
        notices.tell(
                record.id(),
                length.isZero() ? ModerationKeys.MUTED_YOU_FOREVER : ModerationKeys.MUTED_YOU,
                Map.of("time", time, "reason", reason));
        staff.notify(
                STAFF,
                ModerationKeys.STAFF_MUTE,
                Map.of(
                        "staff",
                        actor,
                        "player",
                        record.name(),
                        "time",
                        length.isZero() ? "-" : time,
                        "reason",
                        reason));
        return length.isZero()
                ? Reply.of(ModerationKeys.MUTE_DONE_FOREVER, Text.placeholder("player", record.name()))
                : Reply.of(
                        ModerationKeys.MUTE_DONE,
                        Text.placeholder("player", record.name()),
                        Text.placeholder("time", time));
    }

    public Reply unmute(String actor, String targetName) {
        Optional<Reply> elsewhere = elsewhere();
        if (elsewhere.isPresent()) {
            return elsewhere.get();
        }
        Optional<NameRecord> target = names.byName(targetName);
        if (target.isEmpty() || mutes.of(target.get().id()).isEmpty()) {
            return Reply.of(ModerationKeys.MUTE_NOT, Text.placeholder("player", targetName));
        }
        mutes.active().unmute(target.get().id());
        notices.tell(target.get().id(), ModerationKeys.UNMUTED_YOU, Map.of());
        staff.notify(
                STAFF,
                ModerationKeys.STAFF_UNMUTE,
                Map.of("staff", actor, "player", target.get().name()));
        return Reply.of(
                ModerationKeys.UNMUTE_DONE,
                Text.placeholder("player", target.get().name()));
    }

    private Optional<Reply> elsewhere() {
        if (mutes.ownIsActive()) {
            return Optional.empty();
        }
        return Optional.of(Reply.of(ModerationKeys.MUTE_ELSEWHERE, Text.placeholder("plugin", mutes.source())));
    }
}
