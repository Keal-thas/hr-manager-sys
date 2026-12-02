-- 对象存储里每个文件一条元数据, 供保留期限和定时清理使用.
-- expires_at 为空表示不过期; deleted_at 非空表示对象已从存储删除.
CREATE TABLE file_object (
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

-- 已有文件补登记, 大小和摘要未知的留空, 都不设过期时间
INSERT INTO file_object (storage_key, category, file_size, sha256, created_at)
SELECT storage_key, LOWER(biz_type), file_size, sha256, created_at
FROM file_transfer_log WHERE storage_key IS NOT NULL;

INSERT INTO file_object (storage_key, category, content_type, created_at)
SELECT signature_key, 'signature',
       CASE SUBSTRING_INDEX(signature_key, '.', -1)
           WHEN 'png' THEN 'image/png' WHEN 'jpg' THEN 'image/jpeg' WHEN 'gif' THEN 'image/gif'
           WHEN 'webp' THEN 'image/webp' WHEN 'bmp' THEN 'image/bmp' WHEN 'pdf' THEN 'application/pdf'
       END,
       COALESCE(signature_time, updated_at, created_at, NOW())
FROM attendance_record WHERE signature_key IS NOT NULL;

-- 旧版本的 base64 签名已由 SignatureMigration 复制到对象存储, 升级前须先运行一次旧版本
ALTER TABLE attendance_record DROP COLUMN signature_image;
