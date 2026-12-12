-- Messages a user deleted for themselves ("delete for me"): hidden from that user only, on all their devices.
CREATE TABLE message_hidden (
    message_id VARCHAR(64) NOT NULL REFERENCES messages (message_id),
    user_id    VARCHAR(64) NOT NULL,
    PRIMARY KEY (message_id, user_id)
);
