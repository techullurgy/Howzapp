-- Auth service schema. Portable SQL (Postgres in production, H2 in PostgreSQL mode in tests).

CREATE TABLE accounts (
    user_id    VARCHAR(64)              PRIMARY KEY,
    phone      VARCHAR(16)              NOT NULL UNIQUE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL
);

-- At most one pending code per phone; only the code's SHA-256 is stored.
CREATE TABLE sign_in_challenges (
    phone           VARCHAR(16)              PRIMARY KEY,
    code_hash       VARCHAR(64)              NOT NULL,
    sent_at         TIMESTAMP WITH TIME ZONE NOT NULL,
    expires_at      TIMESTAMP WITH TIME ZONE NOT NULL,
    failed_attempts INT                      NOT NULL DEFAULT 0
);

-- Refresh tokens (SHA-256 only). A family is one sign-in; rotation adds a row and marks the previous one used.
CREATE TABLE refresh_tokens (
    token_hash VARCHAR(64)              PRIMARY KEY,
    family_id  VARCHAR(64)              NOT NULL,
    user_id    VARCHAR(64)              NOT NULL REFERENCES accounts (user_id),
    issued_at  TIMESTAMP WITH TIME ZONE NOT NULL,
    expires_at TIMESTAMP WITH TIME ZONE NOT NULL,
    used_at    TIMESTAMP WITH TIME ZONE,
    revoked    BOOLEAN                  NOT NULL DEFAULT FALSE
);

CREATE INDEX refresh_tokens_family_idx ON refresh_tokens (family_id);
CREATE INDEX refresh_tokens_expires_idx ON refresh_tokens (expires_at);
