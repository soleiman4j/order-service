CREATE TABLE order_items
(
    id               NUMBER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    order_id         NUMBER NOT NULL,
    product_id       NUMBER NOT NULL,
    quantity         NUMBER(10) NOT NULL,
    unit_price       NUMBER(12, 2) NOT NULL,
    line_total       NUMBER(12, 2) NOT NULL,
    created_at       TIMESTAMP WITH TIME ZONE DEFAULT (SYSTIMESTAMP AT TIME ZONE 'UTC') NOT NULL
);

ALTER TABLE order_items
    ADD CONSTRAINT fk_order_items_order
        FOREIGN KEY (order_id) REFERENCES orders (id);

ALTER TABLE order_items
    ADD CONSTRAINT chk_order_items_quantity
        CHECK (quantity > 0);

ALTER TABLE order_items
    ADD CONSTRAINT chk_order_items_unit_price
        CHECK (unit_price > 0);

ALTER TABLE order_items
    ADD CONSTRAINT chk_order_items_line_total
        CHECK (line_total > 0);