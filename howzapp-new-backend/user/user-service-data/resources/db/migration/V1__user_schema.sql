-- User service schema. Portable SQL (Postgres in production, H2 in PostgreSQL mode in tests).

-- One row per account (created from auth's account-created event). Privacy columns hold Audience names.
CREATE TABLE users (
    user_id         VARCHAR(64)              PRIMARY KEY,
    phone           VARCHAR(16)              NOT NULL UNIQUE,
    display_name    VARCHAR(25),
    about           VARCHAR(139),
    avatar_url      VARCHAR(2048),
    privacy_last_seen     VARCHAR(16)        NOT NULL DEFAULT 'EVERYONE',
    privacy_profile_photo VARCHAR(16)        NOT NULL DEFAULT 'EVERYONE',
    privacy_about         VARCHAR(16)        NOT NULL DEFAULT 'EVERYONE',
    created_at      TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at      TIMESTAMP WITH TIME ZONE NOT NULL
);

-- Contact lists, one-directional: owner_id has contact_id in their list.
CREATE TABLE contacts (
    owner_id   VARCHAR(64)              NOT NULL REFERENCES users (user_id),
    contact_id VARCHAR(64)              NOT NULL REFERENCES users (user_id),
    added_at   TIMESTAMP WITH TIME ZONE NOT NULL,
    PRIMARY KEY (owner_id, contact_id)
);

-- Reverse lookups: who has this user in their list (audiences for notifications and privacy checks).
CREATE INDEX contacts_contact_idx ON contacts (contact_id);

-- Last known connection state; updated_at orders connection events so late ones are ignored.
CREATE TABLE presence (
    user_id    VARCHAR(64)              PRIMARY KEY,
    online     BOOLEAN                  NOT NULL,
    last_seen  TIMESTAMP WITH TIME ZONE,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL
);
