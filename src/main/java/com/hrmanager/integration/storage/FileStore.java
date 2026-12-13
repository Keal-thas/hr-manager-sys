package com.hrmanager.integration.storage;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

/**
 * 业务写文件的统一入口: 生成键, 写对象存储, 登记元数据 (大小, 摘要, 过期时间).
 * 键只含类别, 年月和随机编号, 不带个人信息.
 */
@Service
@RequiredArgsConstructor
public class FileStore {

    private static final DateTimeFormatter KEY_MONTH = DateTimeFormatter.ofPattern("yyyy/MM");

    private final FileStorage storage;
    private final FileObjectRegistry registry;
    private final StorageProperties properties;

    /**
     * @param category  文件类别, 如 signature, attendance
     * @param extension 带点的扩展名, 可为空
     * @return 存储键
     */
    public String store(String category, String extension, byte[] content, String contentType) {
        LocalDateTime now = LocalDateTime.now();
        String key = category + "/" + now.format(KEY_MONTH) + "/" + UUID.randomUUID()
                + (extension == null ? "" : extension);
        storage.put(key, content, contentType);

        FileObject object = new FileObject();
        object.setStorageKey(key);
        object.setCategory(category);
        object.setContentType(contentType);
        object.setFileSize((long) content.length);
        object.setSha256(sha256(content));
        object.setCreatedAt(now);
        Integer days = properties.getRetentionDays().get(category);
        if (days != null && days > 0) {
            object.setExpiresAt(now.plusDays(days));
        }
        registry.register(object);
        return key;
    }

    /** 文件不存在 (如超过保留期限已删除) 时返回 null. */
    public byte[] load(String key) {
        return storage.get(key);
    }

    public static String sha256(byte[] content) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(content);
            StringBuilder hex = new StringBuilder(digest.length * 2);
            for (byte value : digest) {
                hex.append(String.format("%02x", value & 0xff));
            }
            return hex.toString();
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }
    }
}
