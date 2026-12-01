package com.hrmanager.attendance.service;

import com.hrmanager.attendance.mapper.AttendanceRecordMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 把旧版本存在数据库里的 base64 签名复制到对象存储. 可重复执行, 不删除原数据.
 * 单条失败只记日志, 下次启动重试.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SignatureMigration implements CommandLineRunner {

    private static final int BATCH = 200;

    private final AttendanceRecordMapper recordMapper;
    private final SignatureStorage signatureStorage;

    @Override
    public void run(String... args) {
        long lastId = 0;
        int migrated = 0;
        int failed = 0;
        List<Long> ids = recordMapper.selectLegacySignatureIds(lastId, BATCH);
        while (!ids.isEmpty()) {
            for (Long id : ids) {
                try {
                    String key = signatureStorage.saveDataUrl(recordMapper.selectLegacySignature(id));
                    recordMapper.updateSignatureKey(id, key);
                    migrated++;
                } catch (RuntimeException ex) {
                    failed++;
                    log.warn("signature migration failed: recordId={}, reason={}", id, ex.getMessage());
                    if (failed >= BATCH) {
                        log.error("signature migration aborted after {} failures", failed);
                        return;
                    }
                }
                lastId = id;
            }
            ids = recordMapper.selectLegacySignatureIds(lastId, BATCH);
        }
        if (migrated > 0 || failed > 0) {
            log.info("signature migration finished: migrated={}, failed={}", migrated, failed);
        }
    }
}
