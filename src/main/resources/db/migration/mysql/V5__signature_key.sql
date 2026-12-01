-- 签名图片改存对象存储, 数据库只存键.
-- signature_image 暂时保留: 启动时由应用复制到对象存储, 核对无误后另行删除.
ALTER TABLE attendance_record ADD COLUMN signature_key VARCHAR(255) AFTER signature_image;
