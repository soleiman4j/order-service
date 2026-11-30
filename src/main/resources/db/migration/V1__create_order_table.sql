CREATE TABLE orders
(
    id               NUMBER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    customer_id      NUMBER NOT NULL,
    status           VARCHAR2(30) DEFAULT 'PENDING' NOT NULL,
    total_amount     NUMBER(12, 2) NOT NULL,
    last_modified_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL
);