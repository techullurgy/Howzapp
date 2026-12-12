-- Uploads: one row per presigned upload. Uncommitted rows are removed (with their object) after their commit grace.
CREATE TABLE uploads (
    upload_id    VARCHAR(32) PRIMARY KEY,
    owner_id     VARCHAR(64) NOT NULL,
    size_bytes   BIGINT NOT NULL,
    created_at   TIMESTAMP WITH TIME ZONE NOT NULL,
    expires_at   TIMESTAMP WITH TIME ZONE NOT NULL,
    committed_at TIMESTAMP WITH TIME ZONE
);

-- Open uploads per owner (the per-user limit).
CREATE INDEX uploads_owner_open ON uploads (owner_id, expires_at);
-- The clean-up's scan of uncommitted, expired uploads.
CREATE INDEX uploads_expires ON uploads (expires_at);
