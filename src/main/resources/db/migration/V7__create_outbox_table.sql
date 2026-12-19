CREATE TABLE outbox
(
    id            NUMBER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    message_id    VARCHAR2(255)                 NOT NULL,
    message_type  VARCHAR2(100)                 NOT NULL,
    topic         VARCHAR2(100)                 NOT NULL,
    payload       CLOB                          NOT NULL,
    status        VARCHAR2(20) DEFAULT 'PENDING' NOT NULL,
    created_at    TIMESTAMP WITH TIME ZONE
        DEFAULT (SYSTIMESTAMP AT TIME ZONE 'UTC') NOT NULL,
    updated_at    TIMESTAMP WITH TIME ZONE
        DEFAULT (SYSTIMESTAMP AT TIME ZONE 'UTC') NOT NULL,
    published_at  TIMESTAMP WITH TIME ZONE,
    error_message VARCHAR2(1000),
    retry_count   NUMBER(10) DEFAULT 0          NOT NULL,
    next_retry_at TIMESTAMP WITH TIME ZONE,
    locked_by     VARCHAR2(100),
    locked_until  TIMESTAMP WITH TIME ZONE,
    CONSTRAINT chk_outbox_retry_count
        CHECK (retry_count >= 0),
    CONSTRAINT chk_outbox_status
        CHECK (status IN ('PENDING', 'PUBLISHED', 'FAILED', 'RETRYING', 'SKIPPED', 'DEAD_LETTER')),
    CONSTRAINT uq_outbox_message_id
        UNIQUE (message_id)
);

-- Index for finding pending messages to publish
CREATE INDEX idx_outbox_status_created ON outbox (status, created_at);

-- Index for retry scheduling
CREATE INDEX idx_outbox_next_retry_at ON outbox (next_retry_at);

-- Index for reclaiming expired leases
CREATE INDEX idx_outbox_locked_until ON outbox (locked_until);
