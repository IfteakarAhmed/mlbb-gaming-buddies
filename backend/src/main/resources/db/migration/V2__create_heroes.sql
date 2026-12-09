CREATE TABLE heroes (
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name       VARCHAR(100) NOT NULL,
    role_type  VARCHAR(20)  NOT NULL CHECK (role_type IN ('TANK', 'FIGHTER', 'ASSASSIN', 'MAGE', 'MARKSMAN', 'SUPPORT')),
    image_url  VARCHAR(1024),
    active     BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ  NOT NULL,
    updated_at TIMESTAMPTZ  NOT NULL
);

-- Hero names are unique regardless of case ("Yi Sun-shin" vs "yi sun-shin").
CREATE UNIQUE INDEX ux_heroes_name_lower ON heroes (LOWER(name));
