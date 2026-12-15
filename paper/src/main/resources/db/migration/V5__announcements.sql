-- Announcement bundles, edited in game: one row per bundle, its announcements as JSON.
CREATE TABLE IF NOT EXISTS {prefix}bundles (
    bundle_id  VARCHAR(32) NOT NULL,
    body       TEXT        NOT NULL,
    PRIMARY KEY (bundle_id)
);
