-- Początkowy schemat: użytkownicy i refresh tokeny (logowanie przez Google).

CREATE TABLE users (
    id         UUID         PRIMARY KEY,
    google_id  VARCHAR(255) NOT NULL UNIQUE,
    email      VARCHAR(255) NOT NULL,
    name       VARCHAR(255),
    role       VARCHAR(255) NOT NULL CHECK (role IN ('CITIZEN', 'MANAGER', 'ADMIN')),
    created_at TIMESTAMP(6) WITH TIME ZONE NOT NULL
);

CREATE TABLE refresh_tokens (
    id         UUID        PRIMARY KEY,
    token_hash VARCHAR(64) NOT NULL UNIQUE,
    user_id    UUID        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    expires_at TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    created_at TIMESTAMP(6) WITH TIME ZONE NOT NULL
);

CREATE INDEX idx_refresh_tokens_user_id ON refresh_tokens (user_id);
