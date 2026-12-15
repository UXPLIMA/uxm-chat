-- What staff did: broadcasts, clears, locks, removed lines, mutes, polls. Swept with the chat log.
CREATE TABLE IF NOT EXISTS {prefix}audit (
    done_at  BIGINT       NOT NULL,
    staff    VARCHAR(32)  NOT NULL,
    action   VARCHAR(32)  NOT NULL,
    target   VARCHAR(64)  NOT NULL,
    detail   VARCHAR(512) NOT NULL
);
CREATE INDEX {prefix}audit_at ON {prefix}audit (done_at);
CREATE INDEX {prefix}audit_target ON {prefix}audit (target);
