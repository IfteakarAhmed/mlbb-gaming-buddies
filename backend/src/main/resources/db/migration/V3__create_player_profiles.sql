CREATE TABLE player_profiles (
    user_id             BIGINT       PRIMARY KEY REFERENCES users (id) ON DELETE CASCADE,
    ign                 VARCHAR(32)  NOT NULL,
    mlbb_user_id        VARCHAR(12)  NOT NULL CHECK (mlbb_user_id ~ '^[0-9]{5,12}$'),
    zone_id             VARCHAR(6)   NOT NULL CHECK (zone_id ~ '^[0-9]{3,6}$'),
    zone_public         BOOLEAN      NOT NULL DEFAULT TRUE,
    main_role           VARCHAR(10)  NOT NULL CHECK (main_role IN ('GOLD', 'EXP', 'MID', 'JUNGLE', 'ROAM')),
    secondary_role      VARCHAR(10)  CHECK (secondary_role IN ('GOLD', 'EXP', 'MID', 'JUNGLE', 'ROAM')),
    highest_rank_tier   VARCHAR(20)  NOT NULL,
    highest_rank_stars  INT          NOT NULL CHECK (highest_rank_stars BETWEEN 0 AND 1000),
    current_rank_tier   VARCHAR(20)  NOT NULL,
    current_rank_stars  INT          NOT NULL CHECK (current_rank_stars BETWEEN 0 AND 1000),
    bio                 VARCHAR(500),
    facebook_url        VARCHAR(300),
    whatsapp            VARCHAR(20),
    contact_visibility  VARCHAR(20)  NOT NULL DEFAULT 'LOGGED_IN'
                        CHECK (contact_visibility IN ('PUBLIC', 'LOGGED_IN', 'TEAM_AND_ADMIN')),
    avatar_url          VARCHAR(1024),
    created_at          TIMESTAMPTZ  NOT NULL,
    updated_at          TIMESTAMPTZ  NOT NULL,
    CONSTRAINT ux_player_profiles_mlbb_id_zone UNIQUE (mlbb_user_id, zone_id),
    CONSTRAINT ck_player_profiles_roles_differ CHECK (secondary_role IS NULL OR secondary_role <> main_role),
    CONSTRAINT ck_player_profiles_highest_tier CHECK (highest_rank_tier IN ('WARRIOR', 'ELITE', 'MASTER', 'GRANDMASTER',
        'EPIC', 'LEGEND', 'MYTHIC', 'MYTHICAL_HONOR', 'MYTHICAL_GLORY', 'MYTHICAL_IMMORTAL')),
    CONSTRAINT ck_player_profiles_current_tier CHECK (current_rank_tier IN ('WARRIOR', 'ELITE', 'MASTER', 'GRANDMASTER',
        'EPIC', 'LEGEND', 'MYTHIC', 'MYTHICAL_HONOR', 'MYTHICAL_GLORY', 'MYTHICAL_IMMORTAL'))
);

CREATE TABLE player_fav_heroes (
    profile_user_id BIGINT NOT NULL REFERENCES player_profiles (user_id) ON DELETE CASCADE,
    hero_id         BIGINT NOT NULL REFERENCES heroes (id),
    sort_order      INT    NOT NULL,
    -- Both constraints are deferred so reordering/swapping heroes in one transaction never trips them half-way.
    PRIMARY KEY (profile_user_id, hero_id) DEFERRABLE INITIALLY DEFERRED,
    CONSTRAINT ux_player_fav_heroes_order UNIQUE (profile_user_id, sort_order) DEFERRABLE INITIALLY DEFERRED
);

CREATE TABLE profile_changes (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    profile_user_id BIGINT       NOT NULL REFERENCES player_profiles (user_id) ON DELETE CASCADE,
    field           VARCHAR(20)  NOT NULL CHECK (field IN ('IGN', 'MLBB_USER_ID', 'ZONE_ID', 'HIGHEST_RANK', 'CURRENT_RANK')),
    old_value       VARCHAR(100),
    new_value       VARCHAR(100),
    changed_at      TIMESTAMPTZ  NOT NULL
);

CREATE INDEX ix_profile_changes_profile ON profile_changes (profile_user_id, changed_at DESC);
