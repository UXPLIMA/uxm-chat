package com.uxplima.chat.adapter.outbound.paper;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.bukkit.Server;
import org.bukkit.entity.Player;

import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

import com.uxplima.chat.application.text.Worded;
import com.uxplima.uxmlib.condition.ItemStore;
import com.uxplima.uxmlib.condition.Wallet;
import com.uxplima.uxmlib.condition.action.ActionContext;
import com.uxplima.uxmlib.condition.action.ActionCostException;
import com.uxplima.uxmlib.condition.action.ActionList;
import com.uxplima.uxmlib.condition.action.NameFill;
import com.uxplima.uxmlib.content.Operands;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.text.message.MessageKey;
import com.uxplima.uxmlib.text.message.Messages;
import com.uxplima.uxmlib.text.style.Styler;

public final class Effects {

    private final Server server;
    private final Scheduler scheduler;
    private final Wallet wallet;
    private final System.Logger log;
    private final Styler styler;
    private final Messages messages;
    private final Set<String> told = ConcurrentHashMap.newKeySet();

    public Effects(
            Server server, Scheduler scheduler, Wallet wallet, System.Logger log, Styler styler, Messages messages) {
        this.server = Objects.requireNonNull(server, "server");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.wallet = Objects.requireNonNull(wallet, "wallet");
        this.log = Objects.requireNonNull(log, "log");
        this.styler = Objects.requireNonNull(styler, "styler");
        this.messages = Objects.requireNonNull(messages, "messages");
    }

    public void run(UUID playerId, String name, List<String> lines, Map<String, String> values) {
        run(playerId, name, lines, values, List.of());
    }

    public void run(
            UUID playerId, String name, List<String> lines, Map<String, String> values, List<TagResolver> bound) {
        if (lines.isEmpty()) {
            return;
        }
        Player player = server.getPlayer(playerId);
        if (player == null) {
            scheduler.global(() -> {
                for (String line : lines) {
                    if (line.startsWith("[console]")) {
                        NameFill.into(fill(line.substring(9).strip(), values), name)
                                .ifPresent(command -> server.dispatchCommand(server.getConsoleSender(), command));
                    }
                }
            });
            return;
        }
        scheduler.entity(player, () -> {
            List<String> filled = lines.stream()
                    .map(line -> fill(line, values))
                    .map(line -> NameFill.into(line, player.getName()).orElse(""))
                    .filter(line -> !line.isEmpty())
                    .toList();
            try {
                ActionList.parse(filled).run(context(player, bound));
            } catch (ActionCostException unpaid) {
                if (told.add(String.valueOf(unpaid.getMessage()))) {
                    log.log(
                            System.Logger.Level.WARNING,
                            "An action line could not move money ({0}), so the lines after it did not run. "
                                    + "[give-money] and [take-money] need an economy plugin such as Vault.",
                            unpaid.getMessage());
                }
            }
        });
    }

    private ActionContext context(Player player, List<TagResolver> bound) {
        return ActionContext.builder(Operands.standard())
                .words(path -> line(player, path, bound))
                .perReader(
                        (reader, path) -> line(reader, path, bound),
                        (reader, line) -> styler.tokens(line, messages.localeOf(reader)))
                .player(player)
                .itemStore(ItemStore.inventory())
                .wallet(wallet)
                .broadcast(server)
                .consoleSink(line -> server.dispatchCommand(server.getConsoleSender(), line))
                .playerSink(line -> player.performCommand(line))
                .later((delay, what) -> scheduler.entityLater(player, delay, what))
                .style(line -> styler.tokens(line, messages.localeOf(player)))
                .build();
    }

    private String line(Audience reader, String path, List<TagResolver> bound) {
        Locale locale = messages.localeOf(reader);
        TagResolver[] values = bound.stream()
                .map(value -> value instanceof Worded worded ? worded.in(locale, messages::expandLine) : value)
                .toArray(TagResolver[]::new);
        return MiniMessage.miniMessage().serialize(messages.render(reader, MessageKey.of(path, path), values));
    }

    private static String fill(String line, Map<String, String> values) {
        String out = line;
        for (Map.Entry<String, String> value : values.entrySet()) {
            out = out.replace("{" + value.getKey() + "}", value.getValue());
        }
        return out;
    }
}
