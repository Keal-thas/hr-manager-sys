package com.hrmanager.integration.storage;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 删除超过保留期限的文件: 删对象, 然后在 file_object 上记删除时间 (登记行保留备查).
 * 删除是幂等的, 多个实例同时执行也没有问题.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class FileCleanupJob {

    private static final int PAGE = 500;

    private final FileObjectMapper mapper;
    private final FileStorage storage;

    /** @return 本次删除的文件数 */
    @Scheduled(cron = "${hrms.storage.cleanup-cron:0 0 4 * * *}")
    public int cleanup() {
        int deleted = 0;
        long lastId = 0;
        List<FileObject> expired;
        do {
            // 按 id 向后翻页: 删除失败的留到下次, 不会让本轮原地打转
            expired = mapper.selectList(Wrappers.<FileObject>lambdaQuery()
                    .le(FileObject::getExpiresAt, LocalDateTime.now())
                    .isNull(FileObject::getDeletedAt)
                    .gt(FileObject::getId, lastId)
                    .orderByAsc(FileObject::getId)
                    .last("limit " + PAGE));
            for (FileObject object : expired) {
                lastId = object.getId();
                try {
                    storage.delete(object.getStorageKey());
                    object.setDeletedAt(LocalDateTime.now());
                    mapper.updateById(object);
                    deleted++;
                } catch (RuntimeException ex) {
                    log.warn("failed to delete expired file, will retry: {}", object.getStorageKey(), ex);
                }
            }
        } while (expired.size() == PAGE);
        if (deleted > 0) {
            log.info("expired files deleted: {}", deleted);
        }
        return deleted;
    }
}
