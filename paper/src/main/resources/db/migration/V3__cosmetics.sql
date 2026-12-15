-- Tags, edited in game: one row per tag, its fields as JSON so a later field needs no migration.
CREATE TABLE IF NOT EXISTS {prefix}tags (
    tag_id  VARCHAR(32) NOT NULL,
    body    TEXT        NOT NULL,
    PRIMARY KEY (tag_id)
);

-- The tag each player wears; no row for one who wears none.
CREATE TABLE IF NOT EXISTS {prefix}tag_worn (
    player_id  VARCHAR(36) NOT NULL,
    tag_id     VARCHAR(32) NOT NULL,
    variant    VARCHAR(32) NOT NULL,
    PRIMARY KEY (player_id)
);

-- Tags a player bought or was given; a permission or a group grants a tag without a row.
CREATE TABLE IF NOT EXISTS {prefix}tag_owned (
    player_id  VARCHAR(36) NOT NULL,
    tag_id     VARCHAR(32) NOT NULL,
    PRIMARY KEY (player_id, tag_id)
);

-- Tags a player pinned to the top of the menu.
CREATE TABLE IF NOT EXISTS {prefix}tag_favourites (
    player_id  VARCHAR(36) NOT NULL,
    tag_id     VARCHAR(32) NOT NULL,
    PRIMARY KEY (player_id, tag_id)
);

-- The chat colour each player chose; no row for one who chose nothing.
CREATE TABLE IF NOT EXISTS {prefix}colour (
    player_id  VARCHAR(36)  NOT NULL,
    preset     VARCHAR(32)  NOT NULL,
    hex        VARCHAR(7)   NOT NULL,
    modifiers  VARCHAR(128) NOT NULL,
    PRIMARY KEY (player_id)
);
