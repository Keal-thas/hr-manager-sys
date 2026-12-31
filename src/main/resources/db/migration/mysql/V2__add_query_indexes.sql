-- 查询路径相关的索引. 上线后新增索引一律用新迁移文件, 不修改 V1.

-- 用户列表默认按创建时间倒序; 考勤批次按状态和部门筛选时按工号排序.
ALTER TABLE sys_user
    ADD INDEX idx_user_created (created_at, id);

ALTER TABLE attendance_record
    DROP INDEX idx_record_batch,
    ADD INDEX idx_record_batch_status (batch_id, status, employee_no),
    ADD INDEX idx_record_batch_dept (batch_id, department_name, employee_no);

ALTER TABLE attendance_penalty
    ADD INDEX idx_penalty_batch_emp (batch_id, employee_no, code);

-- 消息列表按用户, 类型和时间排序; 未读数仍使用 idx_message_user.
ALTER TABLE sys_message
    ADD INDEX idx_message_user_created (user_id, created_at, id),
    ADD INDEX idx_message_user_type_created (user_id, type, created_at, id);

ALTER TABLE message_notice
    ADD INDEX idx_notice_created (created_at, id);

-- 过期文件清理按 deleted_at, expires_at, id 翻页.
ALTER TABLE file_object
    DROP INDEX idx_file_object_expire,
    ADD INDEX idx_file_object_cleanup (deleted_at, expires_at, id);

ALTER TABLE wecom_message_log
    DROP INDEX idx_wecom_log_created,
    ADD INDEX idx_wecom_log_created_id (created_at, id);
