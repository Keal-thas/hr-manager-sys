-- 企业微信推送任务表: 业务数据和待发任务在同一个事务里写入, 由各应用实例的定时任务认领并发送.
-- 状态: PENDING 待发 / SENDING 处理中 (有租约) / SENT 已发 / SKIPPED 跳过 (无企微账号) / DEAD 重试用尽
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
