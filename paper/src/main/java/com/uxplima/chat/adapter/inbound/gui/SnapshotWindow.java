package com.uxplima.chat.adapter.inbound.gui;

import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Objects;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;

import com.uxplima.chat.application.message.SnapshotKeys;
import com.uxplima.chat.domain.snapshot.Snapshot;
import com.uxplima.uxmlib.bedrock.BedrockButton;
import com.uxplima.uxmlib.bedrock.BedrockDetector;
import com.uxplima.uxmlib.bedrock.BedrockScreen;
import com.uxplima.uxmlib.text.Text;
import com.uxplima.uxmlib.text.message.Messages;

public final class SnapshotWindow implements Listener {

    private final Messages messages;
    private final BedrockDetector bedrock;
    private final BedrockScreen screen;

    public SnapshotWindow(Messages messages, BedrockDetector bedrock, BedrockScreen screen) {
        this.messages = Objects.requireNonNull(messages, "messages");
        this.bedrock = Objects.requireNonNull(bedrock, "bedrock");
        this.screen = Objects.requireNonNull(screen, "screen");
    }

    public void open(Player viewer, Snapshot snapshot) {
        ItemStack[] items =
                ItemStack.deserializeItemsFromBytes(Base64.getDecoder().decode(snapshot.body()));
        Component title = messages.render(viewer, titleKey(snapshot), Text.placeholder("player", snapshot.ownerName()));
        if (bedrock.isBedrock(viewer.getUniqueId())) {
            form(viewer, title, items);
            return;
        }
        Holder holder = new Holder();
        Inventory window = Bukkit.createInventory(holder, snapshot.kind().rows() * 9, title);
        holder.inventory = window;
        for (int slot = 0; slot < items.length && slot < window.getSize(); slot++) {
            window.setItem(slot, items[slot]);
        }
        viewer.openInventory(window);
    }

    private void form(Player viewer, Component title, ItemStack[] items) {
        List<String> lines = new ArrayList<>();
        for (ItemStack item : items) {
            if (item != null && !item.isEmpty()) {
                lines.add(plain(messages.render(
                        viewer,
                        SnapshotKeys.FORM_ITEM,
                        Text.placeholder("amount", Integer.toString(item.getAmount())),
                        Text.component("item", item.effectiveName()))));
            }
        }
        String content =
                lines.isEmpty() ? plain(messages.render(viewer, SnapshotKeys.FORM_EMPTY)) : String.join("\n", lines);
        screen.sendSimpleForm(
                viewer,
                plain(title),
                content,
                List.of(new BedrockButton(plain(messages.render(viewer, SnapshotKeys.FORM_CLOSE)), null)),
                tapped -> {});
    }

    private static String plain(Component text) {
        return PlainTextComponentSerializer.plainText().serialize(text);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onClick(InventoryClickEvent event) {
        if (event.getView().getTopInventory().getHolder(false) instanceof Holder) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onDrag(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder(false) instanceof Holder) {
            event.setCancelled(true);
        }
    }

    private static SnapshotKeys titleKey(Snapshot snapshot) {
        return switch (snapshot.kind()) {
            case INVENTORY -> SnapshotKeys.TITLE_INVENTORY;
            case ENDER -> SnapshotKeys.TITLE_ENDER;
            case SHULKER -> SnapshotKeys.TITLE_SHULKER;
        };
    }

    private static final class Holder implements InventoryHolder {

        private Inventory inventory = Bukkit.createInventory(null, 9);

        @Override
        public Inventory getInventory() {
            return inventory;
        }
    }
}
