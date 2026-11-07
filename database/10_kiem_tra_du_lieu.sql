-- MYSQL 8.0+ | PC STORE | UTF-8
SET NAMES utf8mb4;
USE computer_store_db;

-- 1) Tong so ban ghi
SELECT 'products' AS bang,COUNT(*) AS so_ban_ghi FROM products
UNION ALL SELECT 'categories',COUNT(*) FROM categories
UNION ALL SELECT 'attributes',COUNT(*) FROM attributes
UNION ALL SELECT 'product_attributes',COUNT(*) FROM product_attributes
UNION ALL SELECT 'users',COUNT(*) FROM users
UNION ALL SELECT 'suppliers',COUNT(*) FROM suppliers
UNION ALL SELECT 'import_orders',COUNT(*) FROM import_orders
UNION ALL SELECT 'import_order_details',COUNT(*) FROM import_order_details
UNION ALL SELECT 'orders',COUNT(*) FROM orders
UNION ALL SELECT 'order_details',COUNT(*) FROM order_details;

-- 2) So luong rieng cua dot mau
SELECT 'khach_hang_mau' AS nhom, COUNT(*) AS thuc_te,20 AS mong_doi
FROM users WHERE username REGEXP '^demo_java_customer_[0-9]{2}$' AND email=CONCAT(username,'@example.com')
UNION ALL SELECT 'admin_mau',COUNT(*),1 FROM users WHERE username='demo_java_admin' AND email='demo_java_admin@example.com'
UNION ALL SELECT 'nha_cung_cap_mau',COUNT(*),20 FROM suppliers WHERE email REGEXP '^demo_java_supplier_[0-9]{2}@example[.]com$'
UNION ALL SELECT 'phieu_nhap_mau',COUNT(*),20 FROM import_orders WHERE note LIKE 'PCSTORE_DEMO_V1_IMPORT_%'
UNION ALL SELECT 'chi_tiet_nhap_mau',COUNT(*),60 FROM import_order_details d JOIN import_orders h ON h.id=d.import_order_id WHERE h.note LIKE 'PCSTORE_DEMO_V1_IMPORT_%'
UNION ALL SELECT 'don_hang_mau',COUNT(*),20 FROM orders WHERE order_note LIKE 'PCSTORE_DEMO_V1_ORDER_%'
UNION ALL SELECT 'chi_tiet_don_mau',COUNT(*),40 FROM order_details d JOIN orders o ON o.id=d.order_id WHERE o.order_note LIKE 'PCSTORE_DEMO_V1_ORDER_%';

-- 3) Hai ket qua sau phai RONG: tong header phai bang tong chi tiet.
SELECT o.id,o.total_amount,COALESCE(SUM(d.quantity*d.unit_price),0) AS tong_chi_tiet
FROM orders o LEFT JOIN order_details d ON d.order_id=o.id
WHERE o.order_note LIKE 'PCSTORE_DEMO_V1_ORDER_%'
GROUP BY o.id,o.total_amount HAVING o.total_amount<>COALESCE(SUM(d.quantity*d.unit_price),0);
SELECT h.id,h.total_amount,COALESCE(SUM(d.quantity*d.import_price),0) AS tong_chi_tiet
FROM import_orders h LEFT JOIN import_order_details d ON d.import_order_id=h.id
WHERE h.note LIKE 'PCSTORE_DEMO_V1_IMPORT_%'
GROUP BY h.id,h.total_amount HAVING h.total_amount<>COALESCE(SUM(d.quantity*d.import_price),0);

-- 4) Trang thai mong doi: COMPLETED=12, CONFIRMED=3, SHIPPING=2, PENDING=2, CANCELLED=1.
SELECT status,COUNT(*) AS so_don,SUM(total_amount) AS tong_tien
FROM orders WHERE order_note LIKE 'PCSTORE_DEMO_V1_ORDER_%' GROUP BY status;

-- 5) Ket qua sau phai RONG: khong co ton kho am hoac SKU rong.
SELECT id,sku,stock_quantity FROM products WHERE stock_quantity<0 OR sku IS NULL OR TRIM(sku)='';

-- 6) Kiem tra gan quyen cho tai khoan mau: 21 dong, admin la ROLE_ADMIN, khach la ROLE_USER.
SELECT u.username,r.role_name FROM users u JOIN user_roles ur ON ur.user_id=u.id JOIN roles r ON r.id=ur.role_id
WHERE u.username='demo_java_admin' OR u.username REGEXP '^demo_java_customer_[0-9]{2}$'
ORDER BY u.username;

-- 7) Doi chieu phat sinh kho do dot mau; khong coi ton cu la 0.
-- 20 linh kien, moi linh kien nhap them 30. Don PENDING/CANCELLED khong tru kho.
SELECT p.sku,p.name,p.stock_quantity AS ton_hien_tai,
       COALESCE(n.qty,0) AS nhap_mau,COALESCE(x.qty,0) AS xuat_mau,
       COALESCE(n.qty,0)-COALESCE(x.qty,0) AS bien_dong_mau
FROM products p
JOIN (
 SELECT d.product_id,SUM(d.quantity) qty FROM import_order_details d JOIN import_orders h ON h.id=d.import_order_id
 WHERE h.note LIKE 'PCSTORE_DEMO_V1_IMPORT_%' GROUP BY d.product_id
) n ON n.product_id=p.id
LEFT JOIN (
 SELECT d.product_id,SUM(d.quantity) qty FROM order_details d JOIN orders o ON o.id=d.order_id
 WHERE o.order_note LIKE 'PCSTORE_DEMO_V1_ORDER_%' AND o.status IN('CONFIRMED','SHIPPING','COMPLETED') GROUP BY d.product_id
) x ON x.product_id=p.id ORDER BY p.id;

-- 8) Du 4 run_key: USERS, SUPPLIERS, IMPORTS, ORDERS.
-- CHAY LAI 06-09 phai bao BO QUA, khong tang so dong/ton kho.
SELECT run_key,applied_at,description FROM demo_seed_runs ORDER BY applied_at,run_key;
