package com.uxplima.chat.adapter.outbound.paper;

import java.util.Arrays;
import java.util.Base64;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;

import org.bukkit.block.ShulkerBox;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BlockStateMeta;

import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.minimessage.tag.Tag;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

import com.uxplima.chat.application.message.SnapshotKeys;
import com.uxplima.chat.application.port.Chatter;
import com.uxplima.chat.application.port.TokenSource;
import com.uxplima.chat.application.snapshot.Snapshots;
import com.uxplima.chat.application.text.Insert;
import com.uxplima.chat.domain.snapshot.Snapshot;
import com.uxplima.chat.domain.snapshot.SnapshotKind;
import com.uxplima.uxmlib.text.Text;
import com.uxplima.uxmlib.text.message.Messages;
import org.jspecify.annotations.Nullable;

public final class SnapshotTokens implements TokenSource {

    private static final int MAX_BODY = 48 * 1024;

    private final Snapshots snapshots;
    private final Messages messages;
    private final Supplier<String> openCommand;

    public SnapshotTokens(Snapshots snapshots, Messages messages, Supplier<String> openCommand) {
        this.snapshots = Objects.requireNonNull(snapshots, "snapshots");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.openCommand = Objects.requireNonNull(openCommand, "openCommand");
    }

    @Override
    public Optional<Insert> render(String token, Chatter chatter, int start, int end, int index) {
        if (!(chatter instanceof PaperChatter paper)) {
            return Optional.empty();
        }
        SnapshotKind kind =
                switch (token) {
                    case "inv" -> SnapshotKind.INVENTORY;
                    case "ender" -> SnapshotKind.ENDER;
                    case "shulker" -> SnapshotKind.SHULKER;
                    default -> null;
                };
        if (kind == null) {
            return Optional.empty();
        }
        Player player = paper.player();
        ItemStack @Nullable [] items = chatter.onOwnThread(() -> copy(player, kind));
        if (items == null) {
            return Optional.empty();
        }
        String body = Base64.getEncoder().encodeToString(ItemStack.serializeItemsAsBytes(items));
        if (body.length() > MAX_BODY) {
            return Optional.empty();
        }
        Snapshot snapshot = snapshots.take(chatter.id(), chatter.name(), kind, () -> body);
        Component shown = messages.render(Audience.empty(), tokenKey(kind), Text.placeholder("player", chatter.name()))
                .hoverEvent(HoverEvent.showText(messages.render(Audience.empty(), SnapshotKeys.HOVER)))
                .clickEvent(ClickEvent.runCommand(openCommand.get() + " " + snapshot.id()));
        String tag = "uxmtoken" + index;
        return Optional.of(new Insert(
                start,
                end,
                "<" + tag + ">",
                TagResolver.resolver(tag, Tag.selfClosingInserting(shown)),
                "[" + token + "]"));
    }

    private static ItemStack @Nullable [] copy(Player player, SnapshotKind kind) {
        ItemStack[] raw =
                switch (kind) {
                    case INVENTORY -> player.getInventory().getContents();
                    case ENDER -> player.getEnderChest().getContents();
                    case SHULKER -> {
                        ItemStack held = player.getInventory().getItemInMainHand();
                        if (held.getItemMeta() instanceof BlockStateMeta meta
                                && meta.getBlockState() instanceof ShulkerBox box) {
                            yield box.getInventory().getContents();
                        }
                        yield null;
                    }
                };
        if (raw == null) {
            return null;
        }
        return Arrays.stream(raw)
                .map(item -> item == null ? ItemStack.empty() : item.clone())
                .toArray(ItemStack[]::new);
    }

    static SnapshotKeys tokenKey(SnapshotKind kind) {
        return switch (kind) {
            case INVENTORY -> SnapshotKeys.TOKEN_INVENTORY;
            case ENDER -> SnapshotKeys.TOKEN_ENDER;
            case SHULKER -> SnapshotKeys.TOKEN_SHULKER;
        };
    }
}
