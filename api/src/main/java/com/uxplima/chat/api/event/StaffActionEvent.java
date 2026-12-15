package com.uxplima.chat.api.event;

import java.util.Objects;

import org.bukkit.Bukkit;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

public final class StaffActionEvent extends Event {

    private static final HandlerList HANDLERS = new HandlerList();

    private final String staff;
    private final String action;
    private final String target;
    private final String detail;

    public StaffActionEvent(String staff, String action, String target, String detail) {
        super(!Bukkit.isPrimaryThread());
        this.staff = Objects.requireNonNull(staff, "staff");
        this.action = Objects.requireNonNull(action, "action");
        this.target = Objects.requireNonNull(target, "target");
        this.detail = Objects.requireNonNull(detail, "detail");
    }

    public String staff() {
        return staff;
    }

    public String action() {
        return action;
    }

    public String target() {
        return target;
    }

    public String detail() {
        return detail;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
