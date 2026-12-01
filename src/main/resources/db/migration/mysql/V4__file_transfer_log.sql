CREATE TABLE file_transfer_log (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    action VARCHAR(20) NOT NULL,
    biz_type VARCHAR(40) NOT NULL,
    biz_id BIGINT,
    description VARCHAR(255),
    file_name VARCHAR(255),
    file_size BIGINT,
    sha256 CHAR(64),
    storage_key VARCHAR(255),
    success TINYINT(1) NOT NULL,
    row_count INT,
    error_message VARCHAR(500),
    operator_id BIGINT NOT NULL,
    operator_no VARCHAR(50),
    operator_name VARCHAR(100),
    created_at DATETIME NOT NULL,
    KEY idx_file_transfer_log_created (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

UPDATE sys_role SET permissions = CONCAT(permissions, ',admin-transfer')
WHERE code = 'ADMIN' AND permissions IS NOT NULL AND FIND_IN_SET('admin-transfer', permissions) = 0;
