-- Conversation service schema. Portable SQL (Postgres in production, H2 in PostgreSQL mode in tests).

-- direct_key ("a|b", sorted ids) makes one direct chat per pair; NULL for groups. last_seq_no numbers the messages
-- (incremented under the row lock in the sending transaction).
CREATE TABLE conversations (
    conversation_id VARCHAR(64)              PRIMARY KEY,
    type            VARCHAR(8)               NOT NULL,
    title           VARCHAR(100),
    avatar_url      VARCHAR(2048),
    created_by      VARCHAR(64)              NOT NULL,
    created_at      TIMESTAMP WITH TIME ZONE NOT NULL,
    last_seq_no     BIGINT                   NOT NULL DEFAULT 0,
    direct_key      VARCHAR(140)             UNIQUE
);

CREATE TABLE participants (
    conversation_id VARCHAR(64)              NOT NULL REFERENCES conversations (conversation_id),
    user_id         VARCHAR(64)              NOT NULL,
    is_admin        BOOLEAN                  NOT NULL DEFAULT FALSE,
    joined_at       TIMESTAMP WITH TIME ZONE NOT NULL,
    PRIMARY KEY (conversation_id, user_id)
);

CREATE INDEX participants_user_idx ON participants (user_id);

-- content is the data module's JSON encoding (StoredContent); content_kind names it (text, poll, system, image, …).
-- A sender's local_batch_id is unique per conversation (resends are de-duplicated); NULL for system messages.
CREATE TABLE messages (
    message_id      VARCHAR(64)              PRIMARY KEY,
    conversation_id VARCHAR(64)              NOT NULL REFERENCES conversations (conversation_id),
    seq_no          BIGINT                   NOT NULL,
    sender_id       VARCHAR(64)              NOT NULL,
    content_kind    VARCHAR(32)              NOT NULL,
    content         VARCHAR(262144)          NOT NULL,
    sent_at         TIMESTAMP WITH TIME ZONE NOT NULL,
    reply_to        VARCHAR(64),
    forwarded       BOOLEAN                  NOT NULL DEFAULT FALSE,
    edited          BOOLEAN                  NOT NULL DEFAULT FALSE,
    deleted         BOOLEAN                  NOT NULL DEFAULT FALSE,
    local_batch_id  VARCHAR(64),
    CONSTRAINT messages_seq_uq UNIQUE (conversation_id, seq_no),
    CONSTRAINT messages_batch_uq UNIQUE (conversation_id, sender_id, local_batch_id)
);

CREATE TABLE message_reactions (
    message_id VARCHAR(64)              NOT NULL REFERENCES messages (message_id),
    user_id    VARCHAR(64)              NOT NULL,
    emoji      VARCHAR(32)              NOT NULL,
    reacted_at TIMESTAMP WITH TIME ZONE NOT NULL,
    PRIMARY KEY (message_id, user_id)
);

CREATE TABLE message_stars (
    message_id VARCHAR(64) NOT NULL REFERENCES messages (message_id),
    user_id    VARCHAR(64) NOT NULL,
    PRIMARY KEY (message_id, user_id)
);

-- A recipient's progress with a message: served to them (fetched), delivered to a device, read.
CREATE TABLE message_receipts (
    message_id      VARCHAR(64)              NOT NULL REFERENCES messages (message_id),
    user_id         VARCHAR(64)              NOT NULL,
    conversation_id VARCHAR(64)              NOT NULL,
    fetched_at      TIMESTAMP WITH TIME ZONE,
    delivered_at    TIMESTAMP WITH TIME ZONE,
    read_at         TIMESTAMP WITH TIME ZONE,
    PRIMARY KEY (message_id, user_id)
);

CREATE INDEX message_receipts_user_idx ON message_receipts (user_id, conversation_id);

-- Users that exist (from auth's account events).
CREATE TABLE known_users (
    user_id  VARCHAR(64)              PRIMARY KEY,
    added_at TIMESTAMP WITH TIME ZONE NOT NULL
);
