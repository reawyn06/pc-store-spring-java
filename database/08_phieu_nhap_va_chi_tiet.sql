-- MYSQL 8.0+ | PC STORE | UTF-8
SET NAMES utf8mb4;
USE computer_store_db;

CREATE TABLE IF NOT EXISTS demo_seed_runs (
    run_key VARCHAR(80) PRIMARY KEY,
    applied_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    description VARCHAR(255) NOT NULL
) ENGINE=InnoDB;

DROP PROCEDURE IF EXISTS sp_PCSTORE_DEMO_V1_IMPORTS;
DELIMITER $$
CREATE PROCEDURE sp_PCSTORE_DEMO_V1_IMPORTS()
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
    IF EXISTS (SELECT 1 FROM demo_seed_runs WHERE run_key = 'PCSTORE_DEMO_V1_IMPORTS') THEN
        COMMIT;
        DO RELEASE_LOCK('PCSTORE_DEMO_V1');
        SELECT 'DA CHAY TRUOC DO - BO QUA, KHONG THAY DOI KHO' AS ket_qua;
        LEAVE seed;
    END IF;
    IF NOT EXISTS(SELECT 1 FROM demo_seed_runs WHERE run_key='PCSTORE_DEMO_V1_USERS') OR NOT EXISTS(SELECT 1 FROM demo_seed_runs WHERE run_key='PCSTORE_DEMO_V1_SUPPLIERS') THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Chay file 06 va 07 truoc.';
    END IF;
    IF EXISTS(SELECT 1 FROM import_orders WHERE note LIKE 'PCSTORE_DEMO_V1_IMPORT_%') THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Da co phieu mau nhung thieu ledger. Khong seed de tranh cong kho lap.';
    END IF;
    SET v_user=NULL;
    SELECT id INTO v_user FROM users WHERE username='demo_java_admin';
    IF v_user IS NULL THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Khong tim thay admin mau. Kiem tra file 06.'; END IF;
    DROP TEMPORARY TABLE IF EXISTS tmp_demo_pool;
    CREATE TEMPORARY TABLE tmp_demo_pool (
        rn INT AUTO_INCREMENT PRIMARY KEY, product_id BIGINT NOT NULL UNIQUE, price DECIMAL(15,2) NOT NULL
    ) ENGINE=InnoDB;
    INSERT INTO tmp_demo_pool(product_id,price)
    SELECT id,price FROM products WHERE product_type='COMPONENT' AND price>0 ORDER BY id LIMIT 20;
    SELECT COUNT(*) INTO v_count FROM tmp_demo_pool;
    IF v_count <> 20 THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Can it nhat 20 linh kien co gia > 0. Chay file 03 truoc.'; END IF;
    WHILE i <= 20 DO
        SELECT id INTO v_supplier FROM suppliers WHERE email=CONCAT('demo_java_supplier_',LPAD(i,2,'0'),'@example.com');
        INSERT INTO import_orders(supplier_id,user_id,import_date,total_amount,note)
        VALUES(v_supplier,v_user,DATE_ADD('2026-01-02 08:00:00', INTERVAL (i-1) DAY),0,CONCAT('PCSTORE_DEMO_V1_IMPORT_',LPAD(i,2,'0')));
        SET v_id=LAST_INSERT_ID();
        INSERT INTO import_order_details(import_order_id,product_id,quantity,import_price)
        SELECT v_id,product_id,10,ROUND(price*0.70,2) FROM tmp_demo_pool
        WHERE rn IN(i,MOD(i,20)+1,MOD(i+1,20)+1);
        UPDATE import_orders SET total_amount=(SELECT SUM(quantity*import_price) FROM import_order_details WHERE import_order_id=v_id) WHERE id=v_id;
        SET i=i+1;
    END WHILE;
    UPDATE products p JOIN (
        SELECT d.product_id,SUM(d.quantity) qty FROM import_order_details d
        JOIN import_orders h ON h.id=d.import_order_id WHERE h.note LIKE 'PCSTORE_DEMO_V1_IMPORT_%' GROUP BY d.product_id
    ) x ON x.product_id=p.id SET p.stock_quantity=COALESCE(p.stock_quantity,0)+x.qty WHERE p.id > 0;
    DROP TEMPORARY TABLE tmp_demo_pool;
    INSERT INTO demo_seed_runs(run_key, description) VALUES ('PCSTORE_DEMO_V1_IMPORTS', 'Da them 20 phieu nhap 60 chi tiet va cong kho mot lan');
    COMMIT;
    DO RELEASE_LOCK('PCSTORE_DEMO_V1');
    SELECT 'Da them 20 phieu nhap 60 chi tiet va cong kho mot lan' AS ket_qua;
END$$
DELIMITER ;
CALL sp_PCSTORE_DEMO_V1_IMPORTS();
DROP PROCEDURE sp_PCSTORE_DEMO_V1_IMPORTS;
