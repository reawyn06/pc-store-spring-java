-- MYSQL 8.0+ | PC STORE | UTF-8
SET NAMES utf8mb4;
USE computer_store_db;

CREATE TABLE IF NOT EXISTS demo_seed_runs (
    run_key VARCHAR(80) PRIMARY KEY,
    applied_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    description VARCHAR(255) NOT NULL
) ENGINE=InnoDB;

DROP PROCEDURE IF EXISTS sp_PCSTORE_DEMO_V1_SUPPLIERS;
DELIMITER $$
CREATE PROCEDURE sp_PCSTORE_DEMO_V1_SUPPLIERS()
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
    IF EXISTS (SELECT 1 FROM demo_seed_runs WHERE run_key = 'PCSTORE_DEMO_V1_SUPPLIERS') THEN
        COMMIT;
        DO RELEASE_LOCK('PCSTORE_DEMO_V1');
        SELECT 'DA CHAY TRUOC DO - BO QUA, KHONG THAY DOI KHO' AS ket_qua;
        LEAVE seed;
    END IF;
    WHILE i <= 20 DO
        INSERT INTO suppliers(name,phone,email,address)
        SELECT CONCAT('Nhà cung cấp linh kiện mẫu ',LPAD(i,2,'0')), CONCAT('028000000',LPAD(i,2,'0')),
            CONCAT('demo_java_supplier_',LPAD(i,2,'0'),'@example.com'), CONCAT(i*5,' Đường Kho Mẫu, TP.HCM')
        WHERE NOT EXISTS (SELECT 1 FROM suppliers WHERE email=CONCAT('demo_java_supplier_',LPAD(i,2,'0'),'@example.com'));
        SET i=i+1;
    END WHILE;
    SELECT COUNT(*) INTO v_count FROM suppliers WHERE email REGEXP '^demo_java_supplier_[0-9]{2}@example[.]com$';
    IF v_count <> 20 THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Can dung 20 nha cung cap mau, kiem tra email trung.'; END IF;
    INSERT INTO demo_seed_runs(run_key, description) VALUES ('PCSTORE_DEMO_V1_SUPPLIERS', 'Da them 20 nha cung cap mau');
    COMMIT;
    DO RELEASE_LOCK('PCSTORE_DEMO_V1');
    SELECT 'Da them 20 nha cung cap mau' AS ket_qua;
END$$
DELIMITER ;
CALL sp_PCSTORE_DEMO_V1_SUPPLIERS();
DROP PROCEDURE sp_PCSTORE_DEMO_V1_SUPPLIERS;
