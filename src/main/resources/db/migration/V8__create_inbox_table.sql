CREATE TABLE inbox
(
    id            NUMBER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    consumer_id   VARCHAR2(100)                 NOT NULL,
    message_id    VARCHAR2(255)                 NOT NULL,
    message_type  VARCHAR2(100)                 NOT NULL,
    payload       CLOB                          NOT NULL,
    processed_at  TIMESTAMP WITH TIME ZONE,
    created_at    TIMESTAMP WITH TIME ZONE
        DEFAULT (SYSTIMESTAMP AT TIME ZONE 'UTC') NOT NULL,
    error_message VARCHAR2(1000),
    CONSTRAINT uq_inbox_consumer_message
        UNIQUE (consumer_id, message_id),
    CONSTRAINT chk_inbox_consumer_id
        CHECK (LENGTH(consumer_id) > 0),
    CONSTRAINT chk_inbox_message_id
        CHECK (LENGTH(message_id) > 0)
);

-- Index for finding unprocessed messages
CREATE INDEX idx_inbox_consumer_processed ON inbox (consumer_id, processed_at);

-- Index for cleanup of old processed messages
CREATE INDEX idx_inbox_processed_created ON inbox (processed_at, created_at);
