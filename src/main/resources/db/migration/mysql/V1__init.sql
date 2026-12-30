-- 上线前合并后的初始 schema.
-- 后续变更一律新增 Flyway 迁移版本, 不再修改本文件.

CREATE TABLE IF NOT EXISTS sys_department (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键',
    code VARCHAR(10) NOT NULL UNIQUE COMMENT '部门编码, 10 位层级编码',
    name VARCHAR(100) NOT NULL COMMENT '部门名称',
    parent_id BIGINT COMMENT '上级部门 ID, 顶级部门为空',
    level INT NOT NULL COMMENT '部门层级, 最多 5 级',
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' COMMENT '状态: ACTIVE / DISABLED',
    sort INT DEFAULT 0 COMMENT '同级排序值',
    created_at DATETIME COMMENT '创建时间',
    updated_at DATETIME COMMENT '更新时间',
    KEY idx_department_parent (parent_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='部门表';

CREATE TABLE IF NOT EXISTS sys_role (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键',
    code VARCHAR(50) NOT NULL UNIQUE COMMENT '角色编码',
    name VARCHAR(100) NOT NULL COMMENT '角色名称',
    permissions TEXT COMMENT '菜单权限编码列表, 逗号分隔',
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' COMMENT '状态: ACTIVE / DISABLED',
    created_at DATETIME COMMENT '创建时间'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色表';

CREATE TABLE IF NOT EXISTS sys_user (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键',
    employee_no VARCHAR(32) NOT NULL UNIQUE COMMENT '工号',
    password VARCHAR(100) NOT NULL COMMENT 'BCrypt 密码哈希',
    initial_password VARCHAR(100) COMMENT '初始密码 BCrypt 哈希, 用于禁止改回初始密码',
    name VARCHAR(100) NOT NULL COMMENT '姓名',
    phone VARCHAR(32) COMMENT '手机号',
    email VARCHAR(128) COMMENT '邮箱',
    wecom_user_id VARCHAR(64) COMMENT '企业微信 UserID, 为空时按工号映射',
    department_id BIGINT COMMENT '所属部门 ID',
    role_id BIGINT COMMENT '所属角色 ID',
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' COMMENT '状态: ACTIVE / DISABLED',
    must_change_password BOOLEAN DEFAULT FALSE COMMENT '是否必须修改初始密码',
    failed_attempts INT DEFAULT 0 COMMENT '连续登录失败次数',
    locked_until DATETIME COMMENT '登录锁定截止时间',
    session_version INT NOT NULL DEFAULT 0 COMMENT '会话版本, 变化后旧会话失效',
    created_at DATETIME COMMENT '创建时间',
    updated_at DATETIME COMMENT '更新时间',
    KEY idx_user_dept (department_id),
    KEY idx_user_role (role_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';

CREATE TABLE IF NOT EXISTS attendance_batch (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键',
    batch_year INT NOT NULL COMMENT '考勤年份',
    batch_month INT NOT NULL COMMENT '考勤月份 1-12',
    status VARCHAR(20) NOT NULL DEFAULT 'PUBLISHED' COMMENT '批次状态',
    upload_mode VARCHAR(20) NOT NULL DEFAULT 'NEW' COMMENT '上传方式: NEW / OVERWRITE / INCREMENTAL',
    created_by BIGINT COMMENT '上传人用户 ID',
    created_at DATETIME COMMENT '创建时间',
    published_at DATETIME COMMENT '发布时间',
    KEY idx_batch_ym (batch_year, batch_month),
    UNIQUE KEY uk_attendance_batch_ym (batch_year, batch_month)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='考勤批次表';

CREATE TABLE IF NOT EXISTS attendance_record (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键',
    batch_id BIGINT NOT NULL COMMENT '考勤批次 ID',
    employee_no VARCHAR(32) NOT NULL COMMENT '工号',
    user_id BIGINT COMMENT '员工用户 ID',
    name VARCHAR(100) COMMENT '姓名快照',
    department_name VARCHAR(100) COMMENT '部门名称快照',
    status VARCHAR(20) NOT NULL DEFAULT 'UNREAD' COMMENT '状态: UNREAD / READ / CONFIRMED',
    signature_key VARCHAR(255) COMMENT '手写签名文件的对象存储键',
    signature_time DATETIME COMMENT '签名确认时间',
    agree BOOLEAN DEFAULT FALSE COMMENT '是否勾选同意',
    data_json LONGTEXT COMMENT '考勤明细 JSON, 键为字段名',
    created_at DATETIME COMMENT '创建时间',
    updated_at DATETIME COMMENT '更新时间',
    KEY idx_record_batch (batch_id),
    KEY idx_record_user (user_id),
    UNIQUE KEY uk_attendance_record_batch_emp (batch_id, employee_no)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='考勤记录表';

CREATE TABLE IF NOT EXISTS attendance_penalty (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键',
    batch_id BIGINT NOT NULL COMMENT '考勤批次 ID',
    import_type VARCHAR(20) COMMENT '导入方式: NEW / MODIFY',
    code VARCHAR(50) COMMENT '处罚编号, 工号+月份+流水',
    employee_no VARCHAR(32) COMMENT '工号',
    name VARCHAR(100) COMMENT '姓名快照',
    department_name VARCHAR(100) COMMENT '部门名称快照',
    data_json LONGTEXT COMMENT '处罚明细 JSON, 键为字段名',
    created_at DATETIME COMMENT '创建时间',
    KEY idx_penalty_batch (batch_id),
    UNIQUE KEY uk_attendance_penalty_batch_code (batch_id, code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='考勤异常处罚表';

CREATE TABLE IF NOT EXISTS message_notice (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键',
    title VARCHAR(200) NOT NULL COMMENT '通知标题',
    content TEXT COMMENT '通知内容',
    target_type VARCHAR(20) NOT NULL COMMENT '发布范围: ALL / DEPT / USER',
    target_ids TEXT COMMENT '指定部门或用户 ID 列表, 逗号分隔',
    publisher_id BIGINT COMMENT '发布人用户 ID',
    status VARCHAR(20) NOT NULL DEFAULT 'PUBLISHED' COMMENT '状态: PUBLISHED',
    created_at DATETIME COMMENT '创建时间'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='通知表';

CREATE TABLE IF NOT EXISTS notice_template (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键',
    title VARCHAR(200) NOT NULL COMMENT '模板标题',
    content TEXT COMMENT '模板内容',
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' COMMENT '状态: ACTIVE / DISABLED',
    created_at DATETIME COMMENT '创建时间'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='通知模板表';

CREATE TABLE IF NOT EXISTS sys_message (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键',
    user_id BIGINT NOT NULL COMMENT '接收人用户 ID',
    type VARCHAR(30) NOT NULL COMMENT '消息类型: ATTENDANCE / ATTENDANCE_REMIND / ATTENDANCE_ABNORMAL / NOTICE',
    title VARCHAR(200) COMMENT '消息标题',
    content TEXT COMMENT '消息内容',
    biz_id BIGINT COMMENT '关联业务 ID, 如批次或通知 ID',
    read_flag BOOLEAN DEFAULT FALSE COMMENT '是否已读',
    created_at DATETIME COMMENT '创建时间',
    KEY idx_message_user (user_id, read_flag)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='站内消息表';

CREATE TABLE IF NOT EXISTS wecom_message_log (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键',
    user_id BIGINT COMMENT '接收人用户 ID',
    employee_no VARCHAR(32) COMMENT '工号',
    wecom_user_id VARCHAR(64) COMMENT '企业微信 UserID',
    scene VARCHAR(32) COMMENT '业务场景',
    title VARCHAR(200) COMMENT '消息标题',
    content TEXT COMMENT '发送内容快照',
    status VARCHAR(20) NOT NULL COMMENT '发送结果: SENT / SKIPPED / FAILED',
    errcode INT COMMENT '企业微信返回错误码',
    errmsg VARCHAR(500) COMMENT '企业微信返回错误信息',
    created_at DATETIME COMMENT '创建时间',
    KEY idx_wecom_log_user (user_id),
    KEY idx_wecom_log_created (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='企业微信消息发送日志表';

CREATE TABLE IF NOT EXISTS file_transfer_log (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键',
    action VARCHAR(20) NOT NULL COMMENT '动作: IMPORT / EXPORT / DOWNLOAD',
    biz_type VARCHAR(40) NOT NULL COMMENT '业务类型',
    biz_id BIGINT COMMENT '关联业务 ID',
    description VARCHAR(255) COMMENT '操作说明',
    file_name VARCHAR(255) COMMENT '原文件名',
    file_size BIGINT COMMENT '文件大小, 字节',
    sha256 CHAR(64) COMMENT '文件 SHA-256 摘要',
    storage_key VARCHAR(255) COMMENT '对象存储键',
    success TINYINT(1) NOT NULL COMMENT '是否成功',
    row_count INT COMMENT '处理行数',
    error_message VARCHAR(500) COMMENT '失败原因',
    operator_id BIGINT NOT NULL COMMENT '操作人用户 ID',
    operator_no VARCHAR(50) COMMENT '操作人工号',
    operator_name VARCHAR(100) COMMENT '操作人姓名',
    created_at DATETIME NOT NULL COMMENT '创建时间',
    KEY idx_file_transfer_log_created (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='导入导出记录表';

CREATE TABLE IF NOT EXISTS file_object (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键',
    storage_key VARCHAR(255) NOT NULL COMMENT '对象存储键',
    category VARCHAR(40) NOT NULL COMMENT '业务类别: signature / attendance / penalty / offline_signature / notice_recipient',
    content_type VARCHAR(100) COMMENT '文件 MIME 类型',
    file_size BIGINT COMMENT '文件大小, 字节',
    sha256 CHAR(64) COMMENT '文件 SHA-256 摘要',
    created_at DATETIME NOT NULL COMMENT '创建时间',
    expires_at DATETIME COMMENT '过期时间, 为空表示不过期',
    deleted_at DATETIME COMMENT '对象删除时间, 为空表示未删除',
    UNIQUE KEY uk_file_object_key (storage_key),
    KEY idx_file_object_expire (deleted_at, expires_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='对象存储文件登记表';

CREATE TABLE IF NOT EXISTS wecom_task (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键',
    user_id BIGINT NOT NULL COMMENT '接收人用户 ID',
    scene VARCHAR(32) COMMENT '业务场景',
    title VARCHAR(200) COMMENT '消息标题',
    content TEXT COMMENT '消息内容',
    trace_id VARCHAR(32) COMMENT '提交任务时的请求追踪 ID',
    status VARCHAR(16) NOT NULL COMMENT '状态: PENDING / SENDING / SENT / SKIPPED / DEAD',
    attempts INT NOT NULL DEFAULT 0 COMMENT '已尝试次数',
    next_attempt_at DATETIME NOT NULL COMMENT '下次可重试时间',
    locked_until DATETIME NULL COMMENT '认领租约到期时间',
    last_error VARCHAR(500) COMMENT '最后一次失败原因',
    created_at DATETIME COMMENT '创建时间',
    updated_at DATETIME COMMENT '更新时间',
    KEY idx_wecom_task_due (status, next_attempt_at),
    KEY idx_wecom_task_lease (status, locked_until),
    KEY idx_wecom_task_finished (status, updated_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='企业微信异步推送任务表';

CREATE TABLE IF NOT EXISTS SPRING_SESSION (
    PRIMARY_ID            CHAR(36)     NOT NULL COMMENT '主键 UUID',
    SESSION_ID            CHAR(36)     NOT NULL COMMENT '会话 ID',
    CREATION_TIME         BIGINT       NOT NULL COMMENT '创建时间, 毫秒时间戳',
    LAST_ACCESS_TIME      BIGINT       NOT NULL COMMENT '最后访问时间, 毫秒时间戳',
    MAX_INACTIVE_INTERVAL INT          NOT NULL COMMENT '无操作过期秒数',
    EXPIRY_TIME           BIGINT       NOT NULL COMMENT '过期时间, 毫秒时间戳',
    PRINCIPAL_NAME        VARCHAR(100) COMMENT '会话主体名称',
    CONSTRAINT SPRING_SESSION_PK PRIMARY KEY (PRIMARY_ID)
) ENGINE = InnoDB ROW_FORMAT = DYNAMIC COMMENT='Spring Session 会话表';

CREATE UNIQUE INDEX SPRING_SESSION_IX1 ON SPRING_SESSION (SESSION_ID);
CREATE INDEX SPRING_SESSION_IX2 ON SPRING_SESSION (EXPIRY_TIME);
CREATE INDEX SPRING_SESSION_IX3 ON SPRING_SESSION (PRINCIPAL_NAME);

CREATE TABLE IF NOT EXISTS SPRING_SESSION_ATTRIBUTES (
    SESSION_PRIMARY_ID CHAR(36)     NOT NULL COMMENT '所属会话主键',
    ATTRIBUTE_NAME     VARCHAR(200) NOT NULL COMMENT '会话属性名',
    ATTRIBUTE_BYTES    BLOB         NOT NULL COMMENT '会话属性值, 序列化字节',
    CONSTRAINT SPRING_SESSION_ATTRIBUTES_PK PRIMARY KEY (SESSION_PRIMARY_ID, ATTRIBUTE_NAME),
    CONSTRAINT SPRING_SESSION_ATTRIBUTES_FK FOREIGN KEY (SESSION_PRIMARY_ID)
        REFERENCES SPRING_SESSION (PRIMARY_ID) ON DELETE CASCADE
) ENGINE = InnoDB ROW_FORMAT = DYNAMIC COMMENT='Spring Session 会话属性表';
