-- MYSQL 8.0+ | PC STORE | UTF-8
SET NAMES utf8mb4;
USE computer_store_db;

START TRANSACTION;
INSERT INTO categories (id, name, parent_id)
VALUES 
(1, 'PC Ráp Sẵn', NULL),
(2, 'Linh Kiện Máy Tính', NULL),
(3, 'Phụ Kiện', NULL);

INSERT INTO categories (id, name, parent_id)
VALUES 
(4, 'PC Gaming', 1),
(5, 'PC Văn Phòng', 1),
(6, 'PC Đồ Họa - Creator', 1);

INSERT INTO categories (id, name, parent_id)
VALUES 
(7, 'Vi xử lý (CPU)', 2),
(8, 'Bo mạch chủ (Mainboard)', 2),
(9, 'Card màn hình (VGA)', 2),
(10, 'Bộ nhớ trong (RAM)', 2),
(11, 'Ổ cứng SSD', 2),
(12, 'Ổ cứng HDD', 2),
(13, 'Nguồn máy tính (PSU)', 2),
(14,'Vỏ máy tính (Case)', 2),
(15,'Tản nhiệt khí ', 2),
(16,'Tản nhiệt nước AIO ', 2),
(17,'Fan tản nhiệt ', 2);

INSERT INTO categories (id, name, parent_id)
VALUES 
(18, 'Màn hình', 3),
(19, 'Bàn phím', 3),
(20, 'Chuột', 3),
(21, 'Loa', 3),
(22, 'Tai nghe', 3),
(23, 'Webcam', 3),
(24, 'Microphones', 3),
(25, 'Giá treo màn hình', 3);
COMMIT;
