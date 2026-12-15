package com.uxplima.chat.domain.snapshot;

public enum SnapshotKind {
    INVENTORY(5),
    ENDER(3),
    SHULKER(3);

    private final int rows;

    SnapshotKind(int rows) {
        this.rows = rows;
    }

    public int rows() {
        return rows;
    }
}
