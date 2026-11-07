-- MYSQL 8.0+ | PC STORE | UTF-8
SET NAMES utf8mb4;
USE computer_store_db;

CREATE TABLE IF NOT EXISTS demo_seed_runs (
    run_key VARCHAR(80) PRIMARY KEY,
    applied_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    description VARCHAR(255) NOT NULL
) ENGINE=InnoDB;

DROP PROCEDURE IF EXISTS sp_PCSTORE_DEMO_V1_USERS;
DELIMITER $$
CREATE PROCEDURE sp_PCSTORE_DEMO_V1_USERS()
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
    IF EXISTS (SELECT 1 FROM demo_seed_runs WHERE run_key = 'PCSTORE_DEMO_V1_USERS') THEN
        COMMIT;
        DO RELEASE_LOCK('PCSTORE_DEMO_V1');
        SELECT 'DA CHAY TRUOC DO - BO QUA, KHONG THAY DOI KHO' AS ket_qua;
        LEAVE seed;
    END IF;
    INSERT INTO roles(role_name) SELECT 'ROLE_USER' WHERE NOT EXISTS (SELECT 1 FROM roles WHERE role_name='ROLE_USER');
    INSERT INTO roles(role_name) SELECT 'ROLE_ADMIN' WHERE NOT EXISTS (SELECT 1 FROM roles WHERE role_name='ROLE_ADMIN');
    INSERT INTO users(username,password,full_name,email,phone,address,is_active)
    SELECT 'demo_java_admin', '$2b$12$xvZsXEY.X5i4vy0qNOmejOjJG3Af5evigM8QRg3ND7vQ4nw1N4nsW', 'Quản trị dữ liệu mẫu', 'demo_java_admin@example.com', '0900000000', 'Phòng thực hành Java, TP.HCM', 1
    WHERE NOT EXISTS (SELECT 1 FROM users WHERE username='demo_java_admin' OR email='demo_java_admin@example.com');
    WHILE i <= 20 DO
        INSERT INTO users(username,password,full_name,email,phone,address,is_active)
        SELECT CONCAT('demo_java_customer_',LPAD(i,2,'0')), '$2b$12$xvZsXEY.X5i4vy0qNOmejOjJG3Af5evigM8QRg3ND7vQ4nw1N4nsW',
            CONCAT(ELT(MOD(i-1,5)+1,'Nguyễn Minh','Trần Quốc','Lê Thanh','Phạm Gia','Võ Hoàng'),' ',ELT(MOD(i-1,4)+1,'An','Bình','Châu','Dương'),' ',LPAD(i,2,'0')),
            CONCAT('demo_java_customer_',LPAD(i,2,'0'),'@example.com'),
            CONCAT('09000000',LPAD(i,2,'0')), CONCAT(i,' Đường Mẫu, TP.HCM'), 1
        WHERE NOT EXISTS (SELECT 1 FROM users WHERE username=CONCAT('demo_java_customer_',LPAD(i,2,'0')) OR email=CONCAT('demo_java_customer_',LPAD(i,2,'0'),'@example.com'));
        SET i=i+1;
    END WHILE;
    SELECT COUNT(*) INTO v_count FROM users WHERE (username='demo_java_admin' AND email='demo_java_admin@example.com') OR (username REGEXP '^demo_java_customer_[0-9]{2}$' AND email=CONCAT(username,'@example.com'));
    IF v_count <> 21 THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Trung username/email mau. Kiem tra truoc khi seed.'; END IF;
    INSERT INTO user_roles(user_id,role_id)
    SELECT u.id,r.id FROM users u JOIN roles r ON r.role_name=IF(u.username='demo_java_admin','ROLE_ADMIN','ROLE_USER')
    WHERE (u.username='demo_java_admin' OR u.username REGEXP '^demo_java_customer_[0-9]{2}$')
      AND u.email=CONCAT(u.username,'@example.com')
      AND NOT EXISTS(SELECT 1 FROM user_roles ur WHERE ur.user_id=u.id AND ur.role_id=r.id);
    INSERT INTO demo_seed_runs(run_key, description) VALUES ('PCSTORE_DEMO_V1_USERS', 'Da them 20 khach hang va 1 admin mau');
    COMMIT;
    DO RELEASE_LOCK('PCSTORE_DEMO_V1');
    SELECT 'Da them 20 khach hang va 1 admin mau' AS ket_qua;
END$$
DELIMITER ;
CALL sp_PCSTORE_DEMO_V1_USERS();
DROP PROCEDURE sp_PCSTORE_DEMO_V1_USERS;
