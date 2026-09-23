CREATE TABLE punishments (
    id BIGINT NOT NULL PRIMARY KEY,
    target UUID NOT NULL,
    issuer UUID,
    type VARCHAR(16) NOT NULL,
    reason VARCHAR(255) NOT NULL,
    server VARCHAR(64) NOT NULL,
    issued_at BIGINT NOT NULL,
    expires_at BIGINT,
    revoked_at BIGINT,
    revoked_by UUID
);

CREATE INDEX idx_punishments_target ON punishments (target, type);

CREATE TABLE players (
    uuid UUID NOT NULL PRIMARY KEY,
    name VARCHAR(16) NOT NULL,
    last_seen BIGINT NOT NULL
);

CREATE INDEX idx_players_name ON players (name);
