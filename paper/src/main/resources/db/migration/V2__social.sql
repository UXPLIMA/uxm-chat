-- Friendships, one row per side so each side keeps its own favourite flag.
CREATE TABLE IF NOT EXISTS {prefix}friends (
    owner_id   VARCHAR(36) NOT NULL,
    friend_id  VARCHAR(36) NOT NULL,
    since_at   BIGINT      NOT NULL,
    favourite  INTEGER     NOT NULL,
    PRIMARY KEY (owner_id, friend_id)
);
CREATE INDEX {prefix}friends_friend ON {prefix}friends (friend_id);

-- Friend requests waiting for an answer; swept when they lapse.
CREATE TABLE IF NOT EXISTS {prefix}friend_requests (
    from_id  VARCHAR(36) NOT NULL,
    to_id    VARCHAR(36) NOT NULL,
    sent_at  BIGINT      NOT NULL,
    PRIMARY KEY (from_id, to_id)
);
CREATE INDEX {prefix}friend_requests_to ON {prefix}friend_requests (to_id);

-- Letters, and private messages that waited for an offline reader (queued = 1).
CREATE TABLE IF NOT EXISTS {prefix}mail (
    mail_id    VARCHAR(36)  NOT NULL,
    from_id    VARCHAR(36)  NOT NULL,
    from_name  VARCHAR(32)  NOT NULL,
    to_id      VARCHAR(36)  NOT NULL,
    body       TEXT         NOT NULL,
    sent_at    BIGINT       NOT NULL,
    was_read   INTEGER      NOT NULL,
    queued     INTEGER      NOT NULL,
    PRIMARY KEY (mail_id)
);
CREATE INDEX {prefix}mail_to ON {prefix}mail (to_id, sent_at);

-- Saved lines a player sends with one command.
CREATE TABLE IF NOT EXISTS {prefix}quick_replies (
    owner_id  VARCHAR(36)  NOT NULL,
    slot      INTEGER      NOT NULL,
    body      VARCHAR(256) NOT NULL,
    PRIMARY KEY (owner_id, slot)
);

-- Nicks, unique across the network by their plain key.
CREATE TABLE IF NOT EXISTS {prefix}nicks (
    player_id  VARCHAR(36)  NOT NULL,
    nick       VARCHAR(256) NOT NULL,
    nick_key   VARCHAR(32)  NOT NULL,
    PRIMARY KEY (player_id)
);
CREATE INDEX {prefix}nicks_key ON {prefix}nicks (nick_key);
