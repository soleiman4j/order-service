-- Add DEAD_LETTER status to outbox table
ALTER TABLE outbox DROP CONSTRAINT chk_outbox_status;

ALTER TABLE outbox ADD CONSTRAINT chk_outbox_status
    CHECK (status IN ('PENDING', 'PUBLISHED', 'FAILED', 'RETRYING', 'SKIPPED', 'DEAD_LETTER'));