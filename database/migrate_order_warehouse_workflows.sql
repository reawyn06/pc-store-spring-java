USE computer_store_db;
ALTER TABLE orders
    ADD COLUMN cancellation_reason VARCHAR(255),
    ADD COLUMN shipping_carrier VARCHAR(100),
    ADD COLUMN tracking_number VARCHAR(100),
    ADD COLUMN shipped_at DATETIME,
    ADD COLUMN delivered_at DATETIME;
ALTER TABLE import_orders ADD COLUMN received_at DATETIME NULL;
UPDATE import_orders SET received_at = COALESCE(import_date, CURRENT_TIMESTAMP);
ALTER TABLE import_orders MODIFY COLUMN received_at DATETIME NULL DEFAULT CURRENT_TIMESTAMP;

CREATE TABLE order_approval_lock (id INT PRIMARY KEY);
INSERT INTO order_approval_lock (id) VALUES (1);
