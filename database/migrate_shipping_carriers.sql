SET NAMES utf8mb4;
USE computer_store_db;

CREATE TABLE shipping_carriers (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    code VARCHAR(20) NOT NULL UNIQUE,
    name VARCHAR(100) NOT NULL
);

INSERT INTO shipping_carriers (code, name) VALUES
    ('PCSTD', 'PC Store Tiêu chuẩn'),
    ('PCEXP', 'PC Store Nhanh');

ALTER TABLE orders
    ADD COLUMN shipping_carrier_id BIGINT NULL,
    ADD CONSTRAINT fk_orders_shipping_carrier FOREIGN KEY (shipping_carrier_id) REFERENCES shipping_carriers(id);
