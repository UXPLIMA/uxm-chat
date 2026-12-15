package com.uxplima.chat.application.staff;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReference;

import com.uxplima.chat.application.Reply;
import com.uxplima.chat.application.chat.Durations;
import com.uxplima.chat.application.message.StaffKeys;
import com.uxplima.chat.application.port.Chatter;
import com.uxplima.chat.application.port.Online;
import com.uxplima.chat.application.port.Timers;
import com.uxplima.chat.application.text.Clicks;
import com.uxplima.uxmlib.text.Text;
import com.uxplima.uxmlib.text.message.Messages;

public final class Polls {

    private record Poll(String question, List<String> answers, Map<UUID, Integer> votes) {}

    private final Online online;
    private final Messages messages;
    private final Timers timers;
    private final Audit audit;
    private final java.util.function.Supplier<String> voteCommand;
    private final AtomicReference<Optional<Poll>> running = new AtomicReference<>(Optional.empty());

    public Polls(
            Online online,
            Messages messages,
            Timers timers,
            Audit audit,
            java.util.function.Supplier<String> voteCommand) {
        this.online = Objects.requireNonNull(online, "online");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.timers = Objects.requireNonNull(timers, "timers");
        this.audit = Objects.requireNonNull(audit, "audit");
        this.voteCommand = Objects.requireNonNull(voteCommand, "voteCommand");
    }

    public Optional<Reply> start(String staff, Duration length, String written) {
        if (current().isPresent()) {
            return Optional.of(Reply.of(StaffKeys.POLL_RUNNING));
        }
        List<String> parts = new ArrayList<>();
        for (String part : written.split("\\|", -1)) {
            if (!part.isBlank()) {
                parts.add(part.strip());
            }
        }
        if (parts.size() < 3) {
            return Optional.of(Reply.of(StaffKeys.POLL_BAD));
        }
        Poll poll = new Poll(parts.getFirst(), List.copyOf(parts.subList(1, parts.size())), new ConcurrentHashMap<>());
        Optional<Poll> none = current();
        if (none.isPresent() || !running.compareAndSet(none, Optional.of(poll))) {
            return Optional.of(Reply.of(StaffKeys.POLL_RUNNING));
        }
        for (Chatter player : online.all()) {
            show(player, poll, length);
        }
        audit.record(staff, "poll", "-", written);
        timers.later(length, () -> finish(poll));
        return Optional.empty();
    }

    public Reply vote(Chatter player, int number) {
        Optional<Poll> poll = current();
        if (poll.isEmpty()) {
            return Reply.of(StaffKeys.POLL_NONE);
        }
        if (number < 1 || number > poll.get().answers().size()) {
            return Reply.of(StaffKeys.POLL_NO_OPTION, Text.placeholder("number", Integer.toString(number)));
        }
        poll.get().votes().put(player.id(), number - 1);
        return Reply.of(
                StaffKeys.POLL_VOTED,
                Text.placeholder("answer", poll.get().answers().get(number - 1)));
    }

    public Optional<Reply> end() {
        Optional<Poll> poll = current();
        if (poll.isEmpty()) {
            return Optional.of(Reply.of(StaffKeys.POLL_NONE));
        }
        finish(poll.get());
        return Optional.empty();
    }

    private void finish(Poll poll) {
        Optional<Poll> open = current();
        if (open.isEmpty() || open.get() != poll || !running.compareAndSet(open, Optional.empty())) {
            return;
        }
        int[] counts = new int[poll.answers().size()];
        poll.votes().values().forEach(index -> counts[index]++);
        int total = Math.max(1, poll.votes().size());
        for (Chatter player : online.all()) {
            messages.send(
                    player.audience(), StaffKeys.POLL_RESULT_HEADER, Text.placeholder("question", poll.question()));
            for (int index = 0; index < counts.length; index++) {
                messages.send(
                        player.audience(),
                        StaffKeys.POLL_RESULT,
                        Text.placeholder("answer", poll.answers().get(index)),
                        Text.placeholder("votes", Integer.toString(counts[index])),
                        Text.placeholder("percent", Integer.toString(counts[index] * 100 / total)));
            }
        }
    }

    private Optional<Poll> current() {
        return Objects.requireNonNull(running.get(), "running");
    }

    private void show(Chatter player, Poll poll, Duration length) {
        messages.send(
                player.audience(),
                StaffKeys.POLL_STARTED,
                Text.placeholder("question", poll.question()),
                Text.placeholder("time", Durations.of(length)));
        for (int index = 0; index < poll.answers().size(); index++) {
            String number = Integer.toString(index + 1);
            messages.send(
                    player.audience(),
                    StaffKeys.POLL_OPTION,
                    Text.placeholder("number", number),
                    Text.placeholder("answer", poll.answers().get(index)),
                    Clicks.run("vote" + Clicks.SUFFIX, voteCommand.get() + " " + number));
        }
    }
}
