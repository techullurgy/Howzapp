-- Statuses: 24 h each; removed (with their views) a day after they expire.
CREATE TABLE statuses (
    status_id      VARCHAR(64) PRIMARY KEY,
    owner_id       VARCHAR(64) NOT NULL,
    content_kind   VARCHAR(16) NOT NULL,
    content        VARCHAR(16384) NOT NULL,
    created_at     TIMESTAMP WITH TIME ZONE NOT NULL,
    expires_at     TIMESTAMP WITH TIME ZONE NOT NULL,
    local_batch_id VARCHAR(64) NOT NULL,
    CONSTRAINT statuses_owner_batch UNIQUE (owner_id, local_batch_id)
);

-- The feed: active statuses of a set of owners, by creation time.
CREATE INDEX statuses_owner_created ON statuses (owner_id, created_at);
-- The clean-up.
CREATE INDEX statuses_expires ON statuses (expires_at);

-- First view per viewer.
CREATE TABLE status_views (
    status_id VARCHAR(64) NOT NULL REFERENCES statuses (status_id) ON DELETE CASCADE,
    viewer_id VARCHAR(64) NOT NULL,
    viewed_at TIMESTAMP WITH TIME ZONE NOT NULL,
    PRIMARY KEY (status_id, viewer_id)
);

-- This service's copy of the contact lists (user.contact-added / user.contact-removed).
CREATE TABLE contacts (
    owner_id   VARCHAR(64) NOT NULL,
    contact_id VARCHAR(64) NOT NULL,
    PRIMARY KEY (owner_id, contact_id)
);

-- "Who has me": the other half of a mutual check.
CREATE INDEX contacts_contact ON contacts (contact_id, owner_id);
