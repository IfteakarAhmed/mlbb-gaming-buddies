CREATE TABLE users (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    google_sub    VARCHAR(255) NOT NULL UNIQUE,
    email         VARCHAR(320) NOT NULL UNIQUE,
    name          VARCHAR(255) NOT NULL,
    avatar_url    VARCHAR(1024),
    banned        BOOLEAN      NOT NULL DEFAULT FALSE,
    banned_reason VARCHAR(500),
    created_at    TIMESTAMPTZ  NOT NULL,
    updated_at    TIMESTAMPTZ  NOT NULL,
    last_login_at TIMESTAMPTZ
);

CREATE TABLE user_roles (
    user_id BIGINT      NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    role    VARCHAR(20) NOT NULL CHECK (role IN ('PLAYER', 'CASTER', 'ADMIN')),
    PRIMARY KEY (user_id, role)
);
