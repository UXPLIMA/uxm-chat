package com.uxplima.chat.application.staff;

import java.util.List;
import java.util.Objects;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

import com.uxplima.chat.application.Reply;
import com.uxplima.chat.application.message.StaffKeys;
import com.uxplima.chat.application.port.Chatter;
import com.uxplima.chat.application.port.RulesStore;
import com.uxplima.chat.application.text.Clicks;
import com.uxplima.uxmlib.text.Text;

public final class RulesGate {

    private final RulesStore store;
    private final IntSupplier version;
    private final Supplier<List<String>> lines;
    private final Supplier<String> acceptCommand;

    public RulesGate(
            RulesStore store, IntSupplier version, Supplier<List<String>> lines, Supplier<String> acceptCommand) {
        this.store = Objects.requireNonNull(store, "store");
        this.version = Objects.requireNonNull(version, "version");
        this.lines = Objects.requireNonNull(lines, "lines");
        this.acceptCommand = Objects.requireNonNull(acceptCommand, "acceptCommand");
    }

    public List<Reply> show(Chatter player) {
        java.util.ArrayList<Reply> out = new java.util.ArrayList<>();
        out.add(Reply.of(StaffKeys.RULES_HEADER));
        lines.get().forEach(line -> out.add(Reply.of(StaffKeys.RULES_LINE, Text.parsed("line", line))));
        if (version.getAsInt() > 0 && store.accepted(player.id()) < version.getAsInt()) {
            out.add(Reply.of(StaffKeys.RULES_FOOTER, Clicks.run("accept" + Clicks.SUFFIX, acceptCommand.get())));
        }
        return out;
    }

    public Reply accept(Chatter player) {
        int current = version.getAsInt();
        if (current <= 0) {
            return Reply.of(StaffKeys.RULES_NONE);
        }
        store.accept(player.id(), current);
        return Reply.of(StaffKeys.RULES_ACCEPTED);
    }
}
