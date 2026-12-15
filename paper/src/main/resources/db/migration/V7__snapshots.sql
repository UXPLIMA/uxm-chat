-- Read-only copies of an inventory, ender chest or shulker box shown in chat, kept until they expire.
CREATE TABLE IF NOT EXISTS {prefix}snapshots (
    id          VARCHAR(36) NOT NULL,
    owner_id    VARCHAR(36) NOT NULL,
    owner_name  VARCHAR(32) NOT NULL,
    kind        VARCHAR(16) NOT NULL,
    body        TEXT        NOT NULL,
    expires_at  BIGINT      NOT NULL,
    PRIMARY KEY (id)
);
CREATE INDEX {prefix}snapshots_expires ON {prefix}snapshots (expires_at);
