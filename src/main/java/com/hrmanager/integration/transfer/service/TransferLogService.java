package com.hrmanager.integration.transfer.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hrmanager.common.BusinessException;
import com.hrmanager.common.LoginUser;
import com.hrmanager.common.PageResult;
import com.hrmanager.integration.storage.FileStorage;
import com.hrmanager.integration.transfer.dto.StoredFile;
import com.hrmanager.integration.transfer.entity.FileTransferLog;
import com.hrmanager.integration.transfer.mapper.FileTransferLogMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 记录导入, 导出和原文件下载, 并保存导入的原文件.
 * 本类不开事务: 业务事务回滚时, 失败记录仍然保留.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TransferLogService {

    private static final Pattern EXTENSION = Pattern.compile("\\.[A-Za-z0-9]{1,10}$");
    private static final DateTimeFormatter KEY_MONTH = DateTimeFormatter.ofPattern("yyyy/MM");

    private final FileTransferLogMapper mapper;
    private final FileStorage storage;

    /**
     * 先保存原文件再执行导入, 成败都记录.
     *
     * @param onSuccess 用导入结果补充业务 ID, 行数等信息
     */
    public <T> T recordImport(LoginUser operator, TransferBizType type, Long bizId, String description,
                              MultipartFile file, Supplier<T> action, BiConsumer<T, FileTransferLog> onSuccess) {
        FileTransferLog entry = entry("IMPORT", operator, type, bizId, description);
        if (file != null && !file.isEmpty()) {
            archive(entry, file);
        }
        T result = run(entry, action);
        onSuccess.accept(result, entry);
        save(entry);
        return result;
    }

    /** 导出内容可随时重新生成, 只记录不保存. */
    public byte[] recordExport(LoginUser operator, TransferBizType type, Long bizId, String description,
                               String fileName, Supplier<byte[]> action) {
        FileTransferLog entry = entry("EXPORT", operator, type, bizId, description);
        entry.setFileName(fileName);
        byte[] content = run(entry, action);
        describe(entry, content);
        save(entry);
        return content;
    }

    public StoredFile download(LoginUser operator, Long id) {
        FileTransferLog source = mapper.selectById(id);
        if (source == null || source.getStorageKey() == null) {
            throw new BusinessException("原文件不存在");
        }
        FileTransferLog entry = entry("DOWNLOAD", operator, TransferBizType.valueOf(source.getBizType()),
                source.getBizId(), "下载记录 " + id + " 的原文件");
        entry.setFileName(source.getFileName());
        byte[] content = run(entry, () -> storage.get(source.getStorageKey()));
        describe(entry, content);
        save(entry);
        return new StoredFile(source.getFileName(), content);
    }

    public PageResult<FileTransferLog> page(int page, int size, String action, String bizType, Boolean success,
                                            String keyword) {
        LambdaQueryWrapper<FileTransferLog> wrapper = Wrappers.<FileTransferLog>lambdaQuery()
                .eq(StringUtils.hasText(action), FileTransferLog::getAction, action)
                .eq(StringUtils.hasText(bizType), FileTransferLog::getBizType, bizType)
                .eq(success != null, FileTransferLog::getSuccess, success)
                .orderByDesc(FileTransferLog::getId);
        if (StringUtils.hasText(keyword)) {
            String text = keyword.trim();
            wrapper.and(q -> q.like(FileTransferLog::getOperatorNo, text)
                    .or().like(FileTransferLog::getOperatorName, text)
                    .or().like(FileTransferLog::getFileName, text));
        }
        Page<FileTransferLog> result = mapper.selectPage(new Page<>(page, size), wrapper);
        return new PageResult<>(result.getRecords(), result.getTotal(), result.getCurrent(), result.getSize());
    }

    private void archive(FileTransferLog entry, MultipartFile file) {
        String fileName = truncate(file.getOriginalFilename(), 255);
        entry.setFileName(fileName);
        try {
            byte[] content = file.getBytes();
            describe(entry, content);
            // 键里只放业务类型, 月份和随机编号, 不带个人信息
            String key = entry.getBizType().toLowerCase(Locale.ROOT) + "/" + LocalDate.now().format(KEY_MONTH)
                    + "/" + UUID.randomUUID() + extension(fileName);
            storage.put(key, content, file.getContentType());
            entry.setStorageKey(key);
        } catch (IOException | RuntimeException ex) {
            log.error("failed to archive uploaded file", ex);
            fail(entry, "原文件保存失败");
            throw new BusinessException("原文件保存失败, 请稍后重试或联系系统管理员");
        }
    }

    private <T> T run(FileTransferLog entry, Supplier<T> action) {
        try {
            return action.get();
        } catch (BusinessException ex) {
            fail(entry, ex.getMessage());
            throw ex;
        } catch (RuntimeException ex) {
            fail(entry, "系统错误");
            throw ex;
        }
    }

    private FileTransferLog entry(String action, LoginUser operator, TransferBizType type, Long bizId,
                                  String description) {
        FileTransferLog entry = new FileTransferLog();
        entry.setAction(action);
        entry.setBizType(type.name());
        entry.setBizId(bizId);
        entry.setDescription(description);
        entry.setOperatorId(operator.getId());
        entry.setOperatorNo(operator.getEmployeeNo());
        entry.setOperatorName(operator.getName());
        entry.setSuccess(true);
        return entry;
    }

    private void fail(FileTransferLog entry, String message) {
        entry.setSuccess(false);
        entry.setErrorMessage(truncate(message, 500));
        save(entry);
    }

    /** 记录写入失败只告警: 此时业务结果已经确定, 不应再改变返回给用户的结果. */
    private void save(FileTransferLog entry) {
        entry.setCreatedAt(LocalDateTime.now());
        try {
            mapper.insert(entry);
        } catch (RuntimeException ex) {
            log.error("failed to save transfer log: action={}, bizType={}, bizId={}, operatorId={}",
                    entry.getAction(), entry.getBizType(), entry.getBizId(), entry.getOperatorId(), ex);
        }
    }

    private void describe(FileTransferLog entry, byte[] content) {
        entry.setFileSize((long) content.length);
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(content);
            StringBuilder hex = new StringBuilder(digest.length * 2);
            for (byte value : digest) {
                hex.append(String.format("%02x", value & 0xff));
            }
            entry.setSha256(hex.toString());
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }
    }

    private String extension(String fileName) {
        if (fileName == null) {
            return "";
        }
        Matcher matcher = EXTENSION.matcher(fileName);
        return matcher.find() ? matcher.group().toLowerCase(Locale.ROOT) : "";
    }

    private String truncate(String value, int max) {
        return value == null || value.length() <= max ? value : value.substring(0, max);
    }
}
