-- MYSQL 8.0+ | PC STORE | UTF-8
SET NAMES utf8mb4;
-- Tạo Database
CREATE DATABASE IF NOT EXISTS computer_store_db 
CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE computer_store_db;

-- ==========================================
-- 1. NHÓM BẢNG QUẢN LÝ TÀI KHOẢN & BẢO MẬT
-- ==========================================

-- Bảng Quyền hệ thống
CREATE TABLE roles (
    id INT AUTO_INCREMENT PRIMARY KEY,
    role_name VARCHAR(50) NOT NULL UNIQUE
);

-- Bảng Tài khoản người dùng
CREATE TABLE users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(50) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    full_name VARCHAR(100) NOT NULL,
    email VARCHAR(100) NOT NULL UNIQUE,
    phone VARCHAR(20),
    address VARCHAR(255),
    is_active BOOLEAN DEFAULT TRUE,
    reset_token VARCHAR(255),
    reset_token_expiry DATETIME
);

-- Bảng trung gian phân quyền
CREATE TABLE user_roles (
    user_id BIGINT NOT NULL,
    role_id INT NOT NULL,
    PRIMARY KEY (user_id, role_id),
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    FOREIGN KEY (role_id) REFERENCES roles(id) ON DELETE CASCADE
);

-- ==========================================
-- 2. NHÓM BẢNG SẢN PHẨM & DANH MỤC
-- ==========================================

-- Bảng Danh mục
CREATE TABLE categories (
    id INT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    parent_id INT NULL,
    FOREIGN KEY (parent_id) REFERENCES categories(id) ON DELETE SET NULL
);

-- Bảng Sản phẩm chung (PC & Linh kiện);
CREATE TABLE products (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    sku VARCHAR(50) NOT NULL UNIQUE,
    name VARCHAR(255) NOT NULL,
    price DECIMAL(15, 2) NOT NULL,
    stock_quantity INT DEFAULT 0,
		thumbnail VARCHAR(255),
    product_type ENUM('COMPONENT', 'PREBUILT_PC') NOT NULL,
    category_id INT,
    FOREIGN KEY (category_id) REFERENCES categories(id) ON DELETE SET NULL
);

-- ==========================================
-- 3. NHÓM BẢNG NGHIỆP VỤ "BUILD PC" & "TRỪ KHO"
-- ==========================================

-- Bảng Thuộc tính kỹ thuật
CREATE TABLE attributes (
    id INT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL UNIQUE -- vd: 'Socket', 'Chuẩn RAM'
);

-- Bảng Thông số cấu hình chi tiết (EAV);
CREATE TABLE product_attributes (
    product_id BIGINT NOT NULL,
    attribute_id INT NOT NULL,
    value VARCHAR(255) NOT NULL, -- vd: 'LGA1700', 'DDR4'
    PRIMARY KEY (product_id, attribute_id),
    FOREIGN KEY (product_id) REFERENCES products(id) ON DELETE CASCADE,
    FOREIGN KEY (attribute_id) REFERENCES attributes(id) ON DELETE CASCADE
);

-- Bảng Cấu thành PC nguyên bộ
CREATE TABLE prebuilt_components (
    pc_id BIGINT NOT NULL,
    component_id BIGINT NOT NULL,
    quantity INT NOT NULL DEFAULT 1,
    PRIMARY KEY (pc_id, component_id),
    FOREIGN KEY (pc_id) REFERENCES products(id) ON DELETE CASCADE,
    FOREIGN KEY (component_id) REFERENCES products(id) ON DELETE CASCADE
);

-- ==========================================
-- 4. NHÓM BẢNG ĐƠN HÀNG (BÁN HÀNG);
-- ==========================================

-- Bảng Đơn đặt hàng
CREATE TABLE shipping_carriers (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    code VARCHAR(20) NOT NULL UNIQUE,
    name VARCHAR(100) NOT NULL
);

INSERT INTO shipping_carriers (code, name) VALUES
    ('PCSTD', 'PC Store Tiêu chuẩn (mô phỏng)'),
    ('PCEXP', 'PC Store Nhanh (mô phỏng)');

CREATE TABLE orders (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NULL, -- Nullable cho khách vãng lai
    receiver_name VARCHAR(100) NOT NULL,
    receiver_phone VARCHAR(20) NOT NULL,
    receiver_email VARCHAR(100),
    province VARCHAR(100) NOT NULL,
    district VARCHAR(100) NOT NULL,
    address_detail VARCHAR(255) NOT NULL,
    order_note TEXT,
    order_date DATETIME DEFAULT CURRENT_TIMESTAMP,
    total_amount DECIMAL(15, 2) NOT NULL,
    payment_method VARCHAR(50) NOT NULL, -- vd: 'COD', 'VNPAY'
    cancellation_reason VARCHAR(255),
    shipping_carrier VARCHAR(100),
    shipping_carrier_id BIGINT NULL,
    tracking_number VARCHAR(100),
    shipped_at DATETIME,
    delivered_at DATETIME,
    status ENUM('PENDING', 'CONFIRMED', 'SHIPPING', 'COMPLETED', 'CANCELLED') DEFAULT 'PENDING',
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE SET NULL,
    CONSTRAINT fk_orders_shipping_carrier FOREIGN KEY (shipping_carrier_id) REFERENCES shipping_carriers(id)
);

-- Bảng Chi tiết đơn hàng
CREATE TABLE order_details (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_id BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    quantity INT NOT NULL,
    unit_price DECIMAL(15, 2) NOT NULL,
    FOREIGN KEY (order_id) REFERENCES orders(id) ON DELETE CASCADE,
    FOREIGN KEY (product_id) REFERENCES products(id) ON DELETE RESTRICT
);

-- ==========================================
-- 5. NHÓM BẢNG NHẬP HÀNG (QUẢN LÝ KHO);
-- ==========================================

-- Bảng Nhà cung cấp
CREATE TABLE suppliers (
    id INT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    phone VARCHAR(20) NOT NULL,
    email VARCHAR(100),
    address VARCHAR(255)
);

-- Bảng Phiếu nhập hàng
CREATE TABLE import_orders (
    received_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    supplier_id INT NOT NULL,
    user_id BIGINT NOT NULL, -- Người lập phiếu nhập
    import_date DATETIME DEFAULT CURRENT_TIMESTAMP,
    total_amount DECIMAL(15, 2) NOT NULL,
    note TEXT,
    FOREIGN KEY (supplier_id) REFERENCES suppliers(id) ON DELETE RESTRICT,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE RESTRICT
);

-- Bảng Chi tiết phiếu nhập
CREATE TABLE import_order_details (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    import_order_id BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    quantity INT NOT NULL,
    import_price DECIMAL(15, 2) NOT NULL,
    FOREIGN KEY (import_order_id) REFERENCES import_orders(id) ON DELETE CASCADE,
    FOREIGN KEY (product_id) REFERENCES products(id) ON DELETE RESTRICT
);


-- Thông tin truy xuất nguồn, ứng dụng hiện tại có thể bỏ qua bảng phụ này.
CREATE TABLE catalog_sources (
 product_id BIGINT PRIMARY KEY,
 source_url VARCHAR(1024) NOT NULL,
 image_url VARCHAR(1024) NOT NULL,
 captured_on DATE NOT NULL,
 price_status VARCHAR(30) NOT NULL,
 stock_status VARCHAR(30) NOT NULL,
 note VARCHAR(512) NOT NULL,
 FOREIGN KEY (product_id) REFERENCES products(id) ON DELETE CASCADE
);
CREATE TABLE catalog_related_sources (
 product_id BIGINT NOT NULL,
 source_url VARCHAR(1024) NOT NULL,
 FOREIGN KEY (product_id) REFERENCES products(id) ON DELETE CASCADE
);

CREATE TABLE order_approval_lock (id INT PRIMARY KEY);
INSERT INTO order_approval_lock (id) VALUES (1);
