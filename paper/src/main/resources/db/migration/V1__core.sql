-- The name index: the id each name pointed at the last time it logged in, on any server of the network.
CREATE TABLE IF NOT EXISTS {prefix}players (
    player_id  VARCHAR(36)  NOT NULL,
    name       VARCHAR(32)  NOT NULL,
    name_key   VARCHAR(32)  NOT NULL,
    kind       VARCHAR(16)  NOT NULL,
    last_seen  BIGINT       NOT NULL,
    server     VARCHAR(32)  NOT NULL,
    PRIMARY KEY (player_id)
);
CREATE INDEX {prefix}players_name ON {prefix}players (name_key);

-- One row per player who changed anything: toggles, channels, accepted rules, filter score.
CREATE TABLE IF NOT EXISTS {prefix}profile (
    player_id        VARCHAR(36)  NOT NULL,
    toggles_off      VARCHAR(512) NOT NULL,
    mention_style    VARCHAR(16)  NOT NULL,
    dnd_reply        VARCHAR(256) NOT NULL,
    active_channel   VARCHAR(32)  NOT NULL,
    listening        VARCHAR(1024) NOT NULL,
    rules_version    INTEGER      NOT NULL,
    points           INTEGER      NOT NULL,
    points_decayed   BIGINT       NOT NULL,
    PRIMARY KEY (player_id)
);

-- Who ignores whom, and what the ignore hides.
CREATE TABLE IF NOT EXISTS {prefix}ignores (
    owner_id   VARCHAR(36) NOT NULL,
    target_id  VARCHAR(36) NOT NULL,
    mode       VARCHAR(16) NOT NULL,
    PRIMARY KEY (owner_id, target_id)
);

-- The channels, edited in game; body is the channel as JSON.
CREATE TABLE IF NOT EXISTS {prefix}channels (
    channel_id VARCHAR(32) NOT NULL,
    body       TEXT        NOT NULL,
    PRIMARY KEY (channel_id)
);

-- Every public line, swept after the retention the operator set.
CREATE TABLE IF NOT EXISTS {prefix}chat_log (
    line_id     VARCHAR(36)  NOT NULL,
    sender_id   VARCHAR(36)  NOT NULL,
    sender_name VARCHAR(32)  NOT NULL,
    channel     VARCHAR(32)  NOT NULL,
    server      VARCHAR(32)  NOT NULL,
    body        TEXT         NOT NULL,
    said_at     BIGINT       NOT NULL,
    PRIMARY KEY (line_id)
);
CREATE INDEX {prefix}chat_log_at ON {prefix}chat_log (said_at);
CREATE INDEX {prefix}chat_log_sender ON {prefix}chat_log (sender_id, said_at);

-- The plugin's own mutes, used only when no punishment plugin is installed. until_at 0 has no end.
CREATE TABLE IF NOT EXISTS {prefix}mutes (
    player_id  VARCHAR(36)  NOT NULL,
    until_at   BIGINT       NOT NULL,
    reason     VARCHAR(256) NOT NULL,
    muted_by   VARCHAR(32)  NOT NULL,
    PRIMARY KEY (player_id)
);
