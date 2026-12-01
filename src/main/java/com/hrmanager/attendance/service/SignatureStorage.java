package com.hrmanager.attendance.service;

import com.hrmanager.common.BusinessException;
import com.hrmanager.integration.storage.FileStorage;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 签名文件的读写. 对象存储里是原始字节, 接口上仍用 data URL.
 * 数据库事务回滚时已写入的对象会残留, 不影响数据正确性.
 */
@Component
@RequiredArgsConstructor
public class SignatureStorage {

    private static final Pattern DATA_URL = Pattern.compile("^data:([\\w.+-]+/[\\w.+-]+);base64,(.*)$", Pattern.DOTALL);
    private static final DateTimeFormatter KEY_MONTH = DateTimeFormatter.ofPattern("yyyy/MM");

    /** 内容类型与扩展名, 读取时按扩展名还原类型. */
    private static final Map<String, String> EXTENSIONS = new LinkedHashMap<>();

    static {
        EXTENSIONS.put("image/png", "png");
        EXTENSIONS.put("image/jpeg", "jpg");
        EXTENSIONS.put("image/gif", "gif");
        EXTENSIONS.put("image/webp", "webp");
        EXTENSIONS.put("image/bmp", "bmp");
        EXTENSIONS.put("application/pdf", "pdf");
    }

    private final FileStorage storage;

    public boolean supports(String contentType) {
        return EXTENSIONS.containsKey(contentType);
    }

    /** 保存在线签名, 只接受图片的 data URL. */
    public String saveDataUrl(String dataUrl) {
        Matcher matcher = DATA_URL.matcher(dataUrl);
        if (!matcher.matches() || !matcher.group(1).startsWith("image/") || !supports(matcher.group(1))) {
            throw new BusinessException("签名图片格式不正确");
        }
        byte[] content;
        try {
            content = Base64.getMimeDecoder().decode(matcher.group(2));
        } catch (IllegalArgumentException ex) {
            throw new BusinessException("签名图片格式不正确");
        }
        return save(content, matcher.group(1));
    }

    public String save(byte[] content, String contentType) {
        String extension = EXTENSIONS.get(contentType);
        if (extension == null) {
            throw new BusinessException("仅支持图片或PDF签字文件");
        }
        // 键里不带个人信息
        String key = "signature/" + LocalDate.now().format(KEY_MONTH) + "/" + UUID.randomUUID() + "." + extension;
        storage.put(key, content, contentType);
        return key;
    }

    public String loadDataUrl(String key) {
        String extension = key.substring(key.lastIndexOf('.') + 1);
        String contentType = EXTENSIONS.entrySet().stream()
                .filter(entry -> entry.getValue().equals(extension))
                .map(Map.Entry::getKey)
                .findFirst()
                .orElse("application/octet-stream");
        return "data:" + contentType + ";base64," + Base64.getEncoder().encodeToString(storage.get(key));
    }
}
