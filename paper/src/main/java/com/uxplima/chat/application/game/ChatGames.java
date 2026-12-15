package com.uxplima.chat.application.game;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

import com.uxplima.chat.application.Reply;
import com.uxplima.chat.application.chat.Durations;
import com.uxplima.chat.application.chat.LineObserver;
import com.uxplima.chat.application.chat.Prepared;
import com.uxplima.chat.application.message.GameKeys;
import com.uxplima.chat.application.port.Chatter;
import com.uxplima.chat.application.port.Conditions;
import com.uxplima.chat.application.port.GameBus;
import com.uxplima.chat.application.port.GameScoreStore;
import com.uxplima.chat.application.port.Online;
import com.uxplima.chat.application.text.Clicks;
import com.uxplima.chat.domain.game.GameKind;
import com.uxplima.chat.domain.game.Round;
import com.uxplima.chat.domain.game.RoundMaker;
import com.uxplima.uxmlib.text.Text;
import com.uxplima.uxmlib.text.message.MessageKey;
import com.uxplima.uxmlib.text.message.Messages;

public final class ChatGames implements LineObserver {

    public record Settings(
            Duration every,
            Duration answerTime,
            int minOnline,
            boolean host,
            boolean network,
            List<GameKind> kinds,
            List<String> rewards) {

        public Settings {
            Objects.requireNonNull(every, "every");
            Objects.requireNonNull(answerTime, "answerTime");
            kinds = List.copyOf(kinds);
            rewards = List.copyOf(rewards);
        }
    }

    private final Supplier<Settings> settings;
    private final Supplier<RoundMaker> maker;
    private final Online online;
    private final Messages messages;
    private final GameScoreStore scores;
    private final Conditions actions;
    private final GameBus bus;
    private final Consumer<Runnable> async;
    private final Supplier<String> answerCommand;
    private final Clock clock;

    private record State(Optional<Round> current, Instant lastEnd, Instant startedAt, Optional<UUID> lastWinner) {}

    private final AtomicReference<State> state;

    @SuppressWarnings("TooManyParameters")
    public ChatGames(
            Supplier<Settings> settings,
            Supplier<RoundMaker> maker,
            Online online,
            Messages messages,
            GameScoreStore scores,
            Conditions actions,
            GameBus bus,
            Consumer<Runnable> async,
            Supplier<String> answerCommand,
            Clock clock) {
        this.settings = Objects.requireNonNull(settings, "settings");
        this.maker = Objects.requireNonNull(maker, "maker");
        this.online = Objects.requireNonNull(online, "online");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.scores = Objects.requireNonNull(scores, "scores");
        this.actions = Objects.requireNonNull(actions, "actions");
        this.bus = Objects.requireNonNull(bus, "bus");
        this.async = Objects.requireNonNull(async, "async");
        this.answerCommand = Objects.requireNonNull(answerCommand, "answerCommand");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.state =
                new AtomicReference<>(new State(Optional.empty(), clock.instant(), clock.instant(), Optional.empty()));
    }

    public void tick() {
        Settings now = settings.get();
        if (!now.host()) {
            return;
        }
        Instant time = clock.instant();
        State at = state();
        Optional<Round> open = at.current();
        if (open.isPresent()) {
            if (time.isAfter(open.get().until())) {
                expire(open.get());
            }
            return;
        }
        if (at.lastEnd().plus(now.every()).isAfter(time) || online.all().size() < now.minOnline()) {
            return;
        }
        List<GameKind> kinds =
                now.kinds().stream().filter(kind -> maker.get().can(kind)).toList();
        if (!kinds.isEmpty()) {
            start(kinds.get(ThreadLocalRandom.current().nextInt(kinds.size())));
        }
    }

    public Reply start(GameKind kind) {
        Settings now = settings.get();
        Round round = maker.get().make(kind, clock.instant().plus(now.answerTime()), now.network());
        open(round);
        if (round.network()) {
            bus.started(round);
        }
        return Reply.of(GameKeys.STARTED, Text.placeholder("kind", kind.name().toLowerCase(Locale.ROOT)));
    }

    public void started(Round round) {
        open(round);
    }

    @Override
    public void delivered(Prepared line, List<Chatter> readers, boolean local) {
        Optional<Round> open = state().current();
        if (!local || open.isEmpty() || open.get().kind() == GameKind.REACTION) {
            return;
        }
        if (open.get().answeredBy(line.body().plain())) {
            claim(open.get(), line.line().sender(), line.line().senderName());
        }
    }

    public Optional<Reply> answer(Chatter player, String token) {
        Optional<Round> open = state().current();
        if (open.isEmpty()
                || open.get().kind() != GameKind.REACTION
                || !open.get().answeredBy(token)) {
            return Optional.of(Reply.of(GameKeys.LATE));
        }
        claim(open.get(), player.id(), player.name());
        return Optional.empty();
    }

    public void claimed(UUID round, UUID player, String name) {
        Optional<Round> open = state().current();
        if (settings.get().host() && open.isPresent() && open.get().id().equals(round)) {
            decide(open.get(), player, name);
        }
    }

    public void won(UUID round, UUID player, String name, String answer, long millis, boolean continuing) {
        if (closeKeepingWinner(round)) {
            announceWin(player, name, answer, millis, continuing);
        }
    }

    public void ended(UUID round, String answer) {
        if (closeKeepingWinner(round)) {
            everyone(GameKeys.TIMEOUT, Text.placeholder("answer", answer));
        }
    }

    public List<GameScoreStore.Score> top(int count) {
        return scores.top(count);
    }

    private void open(Round round) {
        Instant now = clock.instant();
        state.updateAndGet(at -> new State(Optional.of(round), at.lastEnd(), now, at.lastWinner()));
        Duration left = Duration.between(clock.instant(), round.until());
        for (Chatter player : online.all()) {
            var audience = player.audience();
            String language = messages.localeOf(audience).getLanguage();
            String prompt = round.prompt(language);
            if (round.kind() == GameKind.REACTION) {
                messages.send(
                        audience,
                        GameKeys.REACTION,
                        Clicks.run("answer" + Clicks.SUFFIX, answerCommand.get() + " " + prompt));
            } else {
                messages.send(audience, keyOf(round.kind()), Text.placeholder("prompt", prompt));
            }
            messages.send(audience, GameKeys.TIME, Text.placeholder("time", Durations.of(left)));
        }
    }

    private void claim(Round round, UUID player, String name) {
        if (settings.get().host() || !round.network()) {
            decide(round, player, name);
        } else {
            bus.claim(round.id(), player, name);
        }
    }

    private void decide(Round round, UUID player, String name) {
        Instant now = clock.instant();
        Optional<State> before = close(round.id(), at -> Optional.of(player));
        if (before.isEmpty()) {
            return;
        }
        long millis = Duration.between(before.get().startedAt(), now).toMillis();
        boolean continuing = before.get().lastWinner().filter(player::equals).isPresent();
        String answer = round.anyAnswer();
        if (round.network()) {
            bus.won(round.id(), player, name, answer, millis, continuing);
        }
        announceWin(player, name, answer, millis, continuing);
    }

    private void expire(Round round) {
        String answer = round.anyAnswer();
        if (close(round.id(), at -> Optional.empty()).isEmpty()) {
            return;
        }
        if (round.network()) {
            bus.ended(round.id(), answer);
        }
        everyone(GameKeys.TIMEOUT, Text.placeholder("answer", answer));
    }

    private Optional<State> close(UUID round, Function<State, Optional<UUID>> winner) {
        Instant now = clock.instant();
        while (true) {
            State before = state();
            if (before.current().filter(open -> open.id().equals(round)).isEmpty()) {
                return Optional.empty();
            }
            if (state.compareAndSet(
                    before, new State(Optional.empty(), now, before.startedAt(), winner.apply(before)))) {
                return Optional.of(before);
            }
        }
    }

    private boolean closeKeepingWinner(UUID round) {
        return close(round, State::lastWinner).isPresent();
    }

    private State state() {
        return Objects.requireNonNull(state.get(), "state");
    }

    private void announceWin(UUID player, String name, String answer, long millis, boolean continuing) {
        everyone(
                GameKeys.WON,
                Text.placeholder("player", name),
                Text.placeholder("answer", answer),
                Text.placeholder("time", String.format(Locale.ROOT, "%.1fs", millis / 1000.0)));
        Optional<Chatter> here = online.byId(player);
        if (here.isEmpty()) {
            return;
        }
        actions.act(here.get(), settings.get().rewards(), Map.of("player", name, "answer", answer));
        async.accept(() -> {
            GameScoreStore.Score score = scores.win(player, name, continuing);
            if (score.streak() > 1) {
                everyone(
                        GameKeys.WON_STREAK,
                        Text.placeholder("player", name),
                        Text.placeholder("streak", Integer.toString(score.streak())));
            }
        });
    }

    private void everyone(MessageKey key, net.kyori.adventure.text.minimessage.tag.resolver.TagResolver... values) {
        for (Chatter player : online.all()) {
            messages.send(player.audience(), key, values);
        }
    }

    private static MessageKey keyOf(GameKind kind) {
        return switch (kind) {
            case UNSCRAMBLE -> GameKeys.UNSCRAMBLE;
            case MATH -> GameKeys.MATH;
            case TRIVIA -> GameKeys.TRIVIA;
            case FIRST_TO_TYPE -> GameKeys.FIRST_TO_TYPE;
            case REACTION -> GameKeys.REACTION;
            case FILL_BLANK -> GameKeys.FILL_BLANK;
            case REVERSED -> GameKeys.REVERSED;
        };
    }
}
