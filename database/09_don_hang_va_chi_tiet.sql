-- MYSQL 8.0+ | PC STORE | UTF-8
SET NAMES utf8mb4;
USE computer_store_db;

CREATE TABLE IF NOT EXISTS demo_seed_runs (
    run_key VARCHAR(80) PRIMARY KEY,
    applied_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    description VARCHAR(255) NOT NULL
) ENGINE=InnoDB;

DROP PROCEDURE IF EXISTS sp_PCSTORE_DEMO_V1_ORDERS;
DELIMITER $$
CREATE PROCEDURE sp_PCSTORE_DEMO_V1_ORDERS()
seed: BEGIN
    DECLARE i INT DEFAULT 1;
    DECLARE v_id BIGINT;
    DECLARE v_user BIGINT;
    DECLARE v_supplier INT;
    DECLARE v_product BIGINT;
    DECLARE v_price DECIMAL(15,2);
    DECLARE v_total DECIMAL(15,2);
    DECLARE v_count INT;
    DECLARE v_status VARCHAR(20);
    DECLARE v_lock INT DEFAULT 0;
    DECLARE EXIT HANDLER FOR SQLEXCEPTION
    BEGIN
        ROLLBACK;
        IF v_lock = 1 THEN DO RELEASE_LOCK('PCSTORE_DEMO_V1'); END IF;
        RESIGNAL;
    END;
    SELECT GET_LOCK('PCSTORE_DEMO_V1', 10) INTO v_lock;
    IF COALESCE(v_lock, 0) <> 1 THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Seed dang chay o ket noi khac. Thu lai sau.';
    END IF;
    IF EXISTS(SELECT 1 FROM information_schema.tables WHERE table_schema=DATABASE()
        AND table_name IN('roles','users','user_roles','products','suppliers','import_orders','import_order_details','orders','order_details')
        AND engine <> 'InnoDB') THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Can bang InnoDB de transaction/rollback an toan.';
    END IF;
    START TRANSACTION;
    IF EXISTS (SELECT 1 FROM demo_seed_runs WHERE run_key = 'PCSTORE_DEMO_V1_ORDERS') THEN
        COMMIT;
        DO RELEASE_LOCK('PCSTORE_DEMO_V1');
        SELECT 'DA CHAY TRUOC DO - BO QUA, KHONG THAY DOI KHO' AS ket_qua;
        LEAVE seed;
    END IF;
    IF NOT EXISTS(SELECT 1 FROM demo_seed_runs WHERE run_key='PCSTORE_DEMO_V1_IMPORTS') THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Chay file 06, 07, 08 truoc.';
    END IF;
    IF EXISTS(SELECT 1 FROM orders WHERE order_note LIKE 'PCSTORE_DEMO_V1_ORDER_%') THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Da co don mau nhung thieu ledger. Khong seed de tranh tru kho lap.';
    END IF;
    DROP TEMPORARY TABLE IF EXISTS tmp_demo_pool;
    CREATE TEMPORARY TABLE tmp_demo_pool (
        rn INT AUTO_INCREMENT PRIMARY KEY, product_id BIGINT NOT NULL UNIQUE, price DECIMAL(15,2) NOT NULL
    ) ENGINE=InnoDB;
    INSERT INTO tmp_demo_pool(product_id,price)
    SELECT id,price FROM products WHERE product_type='COMPONENT' AND price>0 ORDER BY id LIMIT 20;
    SELECT COUNT(*) INTO v_count FROM tmp_demo_pool;
    IF v_count <> 20 THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Can it nhat 20 linh kien co gia > 0. Chay file 03 truoc.'; END IF;
    WHILE i <= 20 DO
        SET v_user=NULL;
        SELECT id INTO v_user FROM users WHERE username=CONCAT('demo_java_customer_',LPAD(i,2,'0'));
        IF v_user IS NULL THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Thieu khach hang mau. Kiem tra file 06.'; END IF;
        SET v_status=CASE WHEN i<=12 THEN 'COMPLETED' WHEN i<=15 THEN 'CONFIRMED' WHEN i<=17 THEN 'SHIPPING' WHEN i<=19 THEN 'PENDING' ELSE 'CANCELLED' END;
        INSERT INTO orders(user_id,receiver_name,receiver_phone,receiver_email,province,district,address_detail,order_note,order_date,total_amount,payment_method,status)
        SELECT id,full_name,phone,email,'Thành phố Hồ Chí Minh','Khu vực giao hàng mẫu',CONCAT(i,' Đường Mẫu'),
            CONCAT('PCSTORE_DEMO_V1_ORDER_',LPAD(i,2,'0')),DATE_ADD('2026-02-01 09:30:00', INTERVAL ((i-1)*13) DAY),0,'COD',v_status
        FROM users WHERE id=v_user;
        SET v_id=LAST_INSERT_ID();
        INSERT INTO order_details(order_id,product_id,quantity,unit_price)
        SELECT v_id,product_id,CASE WHEN rn=i THEN 1+MOD(i,3) ELSE 1 END,price
        FROM tmp_demo_pool WHERE rn IN(i,MOD(i+6,20)+1);
        UPDATE orders SET total_amount=(SELECT SUM(quantity*unit_price) FROM order_details WHERE order_id=v_id) WHERE id=v_id;
        SET i=i+1;
    END WHILE;
    DROP TEMPORARY TABLE IF EXISTS tmp_demo_deductions;
    CREATE TEMPORARY TABLE tmp_demo_deductions(product_id BIGINT PRIMARY KEY, qty INT NOT NULL) ENGINE=InnoDB;
    INSERT INTO tmp_demo_deductions
    SELECT d.product_id,SUM(d.quantity) FROM order_details d JOIN orders o ON o.id=d.order_id
    WHERE o.order_note LIKE 'PCSTORE_DEMO_V1_ORDER_%' AND o.status IN('CONFIRMED','SHIPPING','COMPLETED') GROUP BY d.product_id;
    SELECT COUNT(*) INTO v_count FROM tmp_demo_deductions;
    UPDATE products p JOIN tmp_demo_deductions d ON d.product_id=p.id
    SET p.stock_quantity=p.stock_quantity-d.qty WHERE p.stock_quantity>=d.qty AND p.id > 0;
    IF ROW_COUNT() <> v_count THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Ton kho khong du; toan bo file 09 da rollback.'; END IF;
    DROP TEMPORARY TABLE tmp_demo_deductions;
    DROP TEMPORARY TABLE tmp_demo_pool;
    INSERT INTO demo_seed_runs(run_key, description) VALUES ('PCSTORE_DEMO_V1_ORDERS', 'Da them 20 don COD 40 chi tiet va tru kho dung trang thai');
    COMMIT;
    DO RELEASE_LOCK('PCSTORE_DEMO_V1');
    SELECT 'Da them 20 don COD 40 chi tiet va tru kho dung trang thai' AS ket_qua;
END$$
DELIMITER ;
CALL sp_PCSTORE_DEMO_V1_ORDERS();
DROP PROCEDURE sp_PCSTORE_DEMO_V1_ORDERS;
