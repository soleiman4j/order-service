alter TABLE orders
    add
        created_at TIMESTAMP WITH TIME ZONE
            DEFAULT (SYSTIMESTAMP AT TIME ZONE 'UTC') NOT NULL;
ALTER TABLE orders
    ADD CONSTRAINT chk_orders_total_amount
        CHECK (total_amount > 0);
alter table orders
    add constraint chk_orders_status
        check ( status in ('PENDING', 'RESERVING', 'PAYING', 'FINALIZING', 'CONFIRMED', 'COMPENSATING', 'CANCELLED', 'REQUIRES_REVIEW') );

ALTER TABLE orders
    MODIFY last_modified_at TIMESTAMP WITH TIME ZONE
        DEFAULT (SYSTIMESTAMP AT TIME ZONE 'UTC');