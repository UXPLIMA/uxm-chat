-- Chat game winners: wins, the streak running now and the best streak.
CREATE TABLE IF NOT EXISTS {prefix}game_scores (
    player_id    VARCHAR(36) NOT NULL,
    name         VARCHAR(32) NOT NULL,
    wins         INTEGER     NOT NULL,
    streak       INTEGER     NOT NULL,
    best_streak  INTEGER     NOT NULL,
    PRIMARY KEY (player_id)
);
CREATE INDEX {prefix}game_scores_wins ON {prefix}game_scores (wins);
