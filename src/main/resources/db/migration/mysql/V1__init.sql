-- 上线前合并后的初始 schema.
-- 后续变更一律新增 Flyway 迁移版本, 不再修改本文件.

CREATE TABLE IF NOT EXISTS sys_department (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    code VARCHAR(10) NOT NULL UNIQUE,
    name VARCHAR(100) NOT NULL,
    parent_id BIGINT,
    level INT NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    sort INT DEFAULT 0,
    created_at DATETIME,
    updated_at DATETIME,
    KEY idx_department_parent (parent_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS sys_role (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    code VARCHAR(50) NOT NULL UNIQUE,
    name VARCHAR(100) NOT NULL,
    permissions TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at DATETIME
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS sys_user (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    employee_no VARCHAR(32) NOT NULL UNIQUE,
    password VARCHAR(100) NOT NULL,
    initial_password VARCHAR(100),
    name VARCHAR(100) NOT NULL,
    phone VARCHAR(32),
    email VARCHAR(128),
    wecom_user_id VARCHAR(64),
    department_id BIGINT,
    role_id BIGINT,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    must_change_password BOOLEAN DEFAULT FALSE,
    failed_attempts INT DEFAULT 0,
    locked_until DATETIME,
    session_version INT NOT NULL DEFAULT 0,
    created_at DATETIME,
    updated_at DATETIME,
    KEY idx_user_dept (department_id),
    KEY idx_user_role (role_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS attendance_batch (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    batch_year INT NOT NULL,
    batch_month INT NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PUBLISHED',
    upload_mode VARCHAR(20) NOT NULL DEFAULT 'NEW',
    created_by BIGINT,
    created_at DATETIME,
    published_at DATETIME,
    KEY idx_batch_ym (batch_year, batch_month),
    UNIQUE KEY uk_attendance_batch_ym (batch_year, batch_month)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS attendance_record (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    batch_id BIGINT NOT NULL,
    employee_no VARCHAR(32) NOT NULL,
    user_id BIGINT,
    name VARCHAR(100),
    department_name VARCHAR(100),
    status VARCHAR(20) NOT NULL DEFAULT 'UNREAD',
    signature_key VARCHAR(255),
    signature_time DATETIME,
    agree BOOLEAN DEFAULT FALSE,
    data_json LONGTEXT,
    created_at DATETIME,
    updated_at DATETIME,
    KEY idx_record_batch (batch_id),
    KEY idx_record_user (user_id),
    UNIQUE KEY uk_attendance_record_batch_emp (batch_id, employee_no)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS attendance_penalty (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    batch_id BIGINT NOT NULL,
    import_type VARCHAR(20),
    code VARCHAR(50),
    employee_no VARCHAR(32),
    name VARCHAR(100),
    department_name VARCHAR(100),
    data_json LONGTEXT,
    created_at DATETIME,
    KEY idx_penalty_batch (batch_id),
    UNIQUE KEY uk_attendance_penalty_batch_code (batch_id, code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS message_notice (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    title VARCHAR(200) NOT NULL,
    content TEXT,
    target_type VARCHAR(20) NOT NULL,
    target_ids TEXT,
    publisher_id BIGINT,
    status VARCHAR(20) NOT NULL DEFAULT 'PUBLISHED',
    created_at DATETIME
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS notice_template (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    title VARCHAR(200) NOT NULL,
    content TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at DATETIME
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS sys_message (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    type VARCHAR(30) NOT NULL,
    title VARCHAR(200),
    content TEXT,
    biz_id BIGINT,
    read_flag BOOLEAN DEFAULT FALSE,
    created_at DATETIME,
    KEY idx_message_user (user_id, read_flag)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS wecom_message_log (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT,
    employee_no VARCHAR(32),
    wecom_user_id VARCHAR(64),
    scene VARCHAR(32),
    title VARCHAR(200),
    content TEXT,
    status VARCHAR(20) NOT NULL,
    errcode INT,
    errmsg VARCHAR(500),
    created_at DATETIME,
    KEY idx_wecom_log_user (user_id),
    KEY idx_wecom_log_created (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS file_transfer_log (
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

CREATE TABLE IF NOT EXISTS file_object (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    storage_key VARCHAR(255) NOT NULL,
    category VARCHAR(40) NOT NULL,
    content_type VARCHAR(100),
    file_size BIGINT,
    sha256 CHAR(64),
    created_at DATETIME NOT NULL,
    expires_at DATETIME,
    deleted_at DATETIME,
    UNIQUE KEY uk_file_object_key (storage_key),
    KEY idx_file_object_expire (deleted_at, expires_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS wecom_task (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    scene VARCHAR(32),
    title VARCHAR(200),
    content TEXT,
    trace_id VARCHAR(32),
    status VARCHAR(16) NOT NULL,
    attempts INT NOT NULL DEFAULT 0,
    next_attempt_at DATETIME NOT NULL,
    locked_until DATETIME NULL,
    last_error VARCHAR(500),
    created_at DATETIME,
    updated_at DATETIME,
    KEY idx_wecom_task_due (status, next_attempt_at),
    KEY idx_wecom_task_lease (status, locked_until),
    KEY idx_wecom_task_finished (status, updated_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS SPRING_SESSION (
    PRIMARY_ID            CHAR(36)     NOT NULL,
    SESSION_ID            CHAR(36)     NOT NULL,
    CREATION_TIME         BIGINT       NOT NULL,
    LAST_ACCESS_TIME      BIGINT       NOT NULL,
    MAX_INACTIVE_INTERVAL INT          NOT NULL,
    EXPIRY_TIME           BIGINT       NOT NULL,
    PRINCIPAL_NAME        VARCHAR(100),
    CONSTRAINT SPRING_SESSION_PK PRIMARY KEY (PRIMARY_ID)
) ENGINE = InnoDB ROW_FORMAT = DYNAMIC;

CREATE UNIQUE INDEX SPRING_SESSION_IX1 ON SPRING_SESSION (SESSION_ID);
CREATE INDEX SPRING_SESSION_IX2 ON SPRING_SESSION (EXPIRY_TIME);
CREATE INDEX SPRING_SESSION_IX3 ON SPRING_SESSION (PRINCIPAL_NAME);

CREATE TABLE IF NOT EXISTS SPRING_SESSION_ATTRIBUTES (
    SESSION_PRIMARY_ID CHAR(36)     NOT NULL,
    ATTRIBUTE_NAME     VARCHAR(200) NOT NULL,
    ATTRIBUTE_BYTES    BLOB         NOT NULL,
    CONSTRAINT SPRING_SESSION_ATTRIBUTES_PK PRIMARY KEY (SESSION_PRIMARY_ID, ATTRIBUTE_NAME),
    CONSTRAINT SPRING_SESSION_ATTRIBUTES_FK FOREIGN KEY (SESSION_PRIMARY_ID)
        REFERENCES SPRING_SESSION (PRIMARY_ID) ON DELETE CASCADE
) ENGINE = InnoDB ROW_FORMAT = DYNAMIC;
