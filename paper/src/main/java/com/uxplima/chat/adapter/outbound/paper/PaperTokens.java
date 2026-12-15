package com.uxplima.chat.adapter.outbound.paper;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.Tag;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

import com.uxplima.chat.application.port.Chatter;
import com.uxplima.chat.application.port.TokenSource;
import com.uxplima.chat.application.text.Escapes;
import com.uxplima.chat.application.text.Insert;
import com.uxplima.uxmlib.condition.Wallet;

public final class PaperTokens implements TokenSource {

    public record Settings(
            Map<String, String> names,
            Map<String, String> permissions,
            Set<String> commands,
            int maxItemBytes,
            Set<Material> blocked) {}

    private final Supplier<Settings> settings;
    private final Wallet money;
    private final Supplier<Map<String, TokenSource>> more;
    private final java.time.Clock clock;

    public PaperTokens(
            Supplier<Settings> settings, Wallet money, Supplier<Map<String, TokenSource>> more, java.time.Clock clock) {
        this.settings = Objects.requireNonNull(settings, "settings");
        this.money = Objects.requireNonNull(money, "money");
        this.more = Objects.requireNonNull(more, "more");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    @Override
    public Optional<Insert> render(String token, Chatter chatter, int start, int end, int index) {
        if (!(chatter instanceof PaperChatter paper)) {
            return Optional.empty();
        }
        Settings current = settings.get();
        if (token.startsWith("/")) {
            return command(token, start, end, current);
        }
        String kind = current.names().get(token);
        if (kind == null) {
            return Optional.empty();
        }
        String permission = current.permissions().getOrDefault(kind, "");
        if (!permission.isEmpty() && !chatter.hasPermission(permission)) {
            return Optional.empty();
        }
        Player player = paper.player();
        String tag = "uxmtoken" + index;
        return switch (kind) {
            case "item" -> item(player, chatter, tag, start, end, current);
            case "ping" -> text(start, end, String.valueOf(player.getPing()) + "ms");
            case "pos" ->
                text(
                        start,
                        end,
                        (int) chatter.x() + ", " + (int) chatter.y() + ", " + (int) chatter.z() + " (" + chatter.world()
                                + ")");
            case "time" -> text(start, end, LocalTime.now(clock).format(DateTimeFormatter.ofPattern("HH:mm")));
            case "gametime" -> text(start, end, gameTime(player.getWorld().getTime()));
            case "money" -> text(start, end, String.format(java.util.Locale.ROOT, "%,.2f", money.balance(player, "")));
            default ->
                Optional.ofNullable(more.get().get(kind))
                        .flatMap(source -> source.render(kind, chatter, start, end, index));
        };
    }

    private Optional<Insert> item(Player player, Chatter chatter, String tag, int start, int end, Settings current) {
        ItemStack held = chatter.onOwnThread(
                () -> player.getInventory().getItemInMainHand().clone());
        if (held == null || held.getType().isAir()) {
            return Optional.empty();
        }
        Component name = held.displayName();
        boolean guarded =
                current.blocked().contains(held.getType()) || held.serializeAsBytes().length > current.maxItemBytes();
        if (guarded) {
            name = name.hoverEvent(null);
        }
        String plain =
                "[" + held.getType().getKey().getKey() + (held.getAmount() > 1 ? " x" + held.getAmount() : "") + "]";
        Component shown = held.getAmount() > 1 ? name.append(Component.text(" x" + held.getAmount())) : name;
        TagResolver resolver = TagResolver.resolver(tag, Tag.selfClosingInserting(shown));
        return Optional.of(new Insert(start, end, "<" + tag + ">", resolver, plain));
    }

    private static Optional<Insert> command(String token, int start, int end, Settings current) {
        if (!current.commands().contains(token.toLowerCase(java.util.Locale.ROOT))) {
            return Optional.empty();
        }
        String escaped = Escapes.escape(token);
        String source =
                "<click:run_command:'" + Escapes.quoted(token) + "'><underlined>" + escaped + "</underlined></click>";
        return Optional.of(new Insert(start, end, source, null, token));
    }

    private static Optional<Insert> text(int start, int end, String value) {
        return Optional.of(new Insert(start, end, Escapes.escape(value), null, value));
    }

    private static String gameTime(long ticks) {
        long hours = (ticks / 1000 + 6) % 24;
        long minutes = (ticks % 1000) * 60 / 1000;
        return String.format(java.util.Locale.ROOT, "%02d:%02d", hours, minutes);
    }
}
