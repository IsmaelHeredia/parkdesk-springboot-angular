CREATE TABLE app_user (
    id                    UUID         PRIMARY KEY,
    username              VARCHAR(30)  NOT NULL,
    password_hash         VARCHAR(100) NOT NULL,
    must_change_password  BOOLEAN      NOT NULL DEFAULT FALSE,
    failed_attempts       INTEGER      NOT NULL DEFAULT 0,
    locked_until          TIMESTAMPTZ,
    token_version         INTEGER      NOT NULL DEFAULT 0,
    avatar_updated_at     TIMESTAMPTZ,
    created_at            TIMESTAMPTZ  NOT NULL,
    version               BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT uq_app_user_username UNIQUE (username),
    CONSTRAINT ck_app_user_username CHECK (username ~ '^[a-z0-9._-]{3,30}$')
);

CREATE TABLE user_avatar (
    user_id       UUID        PRIMARY KEY REFERENCES app_user (id) ON DELETE CASCADE,
    content_type  VARCHAR(30) NOT NULL,
    data          BYTEA       NOT NULL,
    CONSTRAINT ck_user_avatar_type CHECK (content_type IN ('image/png', 'image/jpeg', 'image/webp')),
    CONSTRAINT ck_user_avatar_size CHECK (octet_length(data) BETWEEN 1 AND 524288)
);
