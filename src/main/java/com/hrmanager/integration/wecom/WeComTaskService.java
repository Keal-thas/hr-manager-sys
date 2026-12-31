package com.hrmanager.integration.wecom;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hrmanager.common.PageResult;
import com.hrmanager.common.FeatureProperties;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.hrmanager.common.RequestLogFilter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

/**
 * 企业微信推送任务队列 (ADR-018). 任务和业务数据在同一个事务里写入, 多个应用实例的定时任务用
 * FOR UPDATE SKIP LOCKED 认领, 不会重复处理; 实例崩溃后租约到期, 任务自动回到待发.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WeComTaskService {

    private static final int ERROR_MAX = 500;
    private static final int CLEANUP_BATCH = 1000;

    private final WeComProperties properties;
    private final FeatureProperties features;
    private final WeComTaskMapper taskMapper;
    private final WeComMessageLogMapper logMapper;

    /** 在调用方的事务里写入一条待发任务. 企微没有启用时什么都不做. */
    @Transactional
    public void enqueue(Long userId, String scene, String title, String content) {
        if (userId == null || !properties.isReady(features.isWecomEnabled())) {
            return;
        }
        WeComTask task = new WeComTask();
        task.setUserId(userId);
        task.setScene(scene);
        task.setTitle(title);
        task.setContent(content);
        task.setTraceId(MDC.get(RequestLogFilter.TRACE_ID));
        task.setStatus(WeComTaskStatus.PENDING);
        task.setAttempts(0);
        task.setNextAttemptAt(LocalDateTime.now());
        taskMapper.insert(task);
    }

    /** 认领一批到期的任务: 先回收过期租约, 再锁定并标记为处理中. */
    @Transactional
    public List<WeComTask> claim(int limit) {
        taskMapper.releaseExpired();
        List<Long> ids = taskMapper.lockDue(limit);
        if (ids.isEmpty()) {
            return Collections.emptyList();
        }
        taskMapper.markSending(ids, properties.getTask().getLeaseSeconds());
        return taskMapper.selectBatchIds(ids);
    }

    /** 根据发送结果更新任务: 成功, 跳过, 稍后重试, 或重试用尽进入 DEAD. 终态同时写发送日志. */
    @Transactional
    public void complete(WeComTask task, WeComNotifier.Delivery delivery) {
        WeComMessageLog entry = delivery.getEntry();
        String error = truncate(entry.getErrmsg());
        if (entry.getStatus() == WeComSendStatus.SENT) {
            finishWithLog(task, WeComTaskStatus.SENT, null, entry);
        } else if (entry.getStatus() == WeComSendStatus.SKIPPED) {
            finishWithLog(task, WeComTaskStatus.SKIPPED, error, entry);
        } else {
            int attemptsMade = (task.getAttempts() == null ? 0 : task.getAttempts()) + 1;
            WeComRetryPolicy policy = new WeComRetryPolicy(
                    properties.getTask().getRetryDelaysSeconds(), properties.getTask().getMaxAttempts());
            if (policy.isFinal(attemptsMade, delivery.isRetryable())) {
                log.warn("wecom task gave up, id={}, attempts={}, error={}", task.getId(), attemptsMade, error);
                finishWithLog(task, WeComTaskStatus.DEAD, error, entry);
            } else {
                int delay = policy.delaySeconds(attemptsMade);
                taskMapper.retryLater(task.getId(), delay, error);
                log.info("wecom task will retry, id={}, attempts={}, delay={}s", task.getId(), attemptsMade, delay);
            }
        }
    }

    /** 把所有死信放回队列重新发送. 返回条数. */
    @Transactional
    public int reviveDead() {
        return taskMapper.reviveDead();
    }

    public PageResult<WeComMessageLog> logs(int page, int size) {
        Page<WeComMessageLog> result = logMapper.selectPage(new Page<>(page, size),
                Wrappers.<WeComMessageLog>lambdaQuery().orderByDesc(WeComMessageLog::getCreatedAt)
                        .orderByDesc(WeComMessageLog::getId));
        return new PageResult<>(result.getRecords(), result.getTotal(), result.getCurrent(), result.getSize());
    }

    public long count(WeComTaskStatus status) {
        return taskMapper.selectCount(Wrappers.<WeComTask>lambdaQuery().eq(WeComTask::getStatus, status));
    }

    /**
     * 清理历史任务. 数据库没有 Redis 那样的自动过期, 靠定时任务按时间条件分批删除;
     * 每批单独提交, 多个实例同时执行也没有副作用.
     */
    public void cleanup() {
        int finished = 0;
        int dead = 0;
        int n;
        do {
            n = taskMapper.deleteFinished(properties.getTask().getFinishedRetentionDays(), CLEANUP_BATCH);
            finished += n;
        } while (n >= CLEANUP_BATCH);
        do {
            n = taskMapper.deleteDead(properties.getTask().getDeadRetentionDays(), CLEANUP_BATCH);
            dead += n;
        } while (n >= CLEANUP_BATCH);
        if (finished + dead > 0) {
            log.info("wecom task cleanup, finished={}, dead={}", finished, dead);
        }
    }

    private void finishWithLog(WeComTask task, WeComTaskStatus status, String error, WeComMessageLog entry) {
        // 0 行表示租约已过期并被别的实例接手, 那边会负责结果, 这里不重复写日志
        if (taskMapper.finish(task.getId(), status, error) > 0) {
            logMapper.insert(entry);
        }
    }

    private String truncate(String text) {
        if (text == null) {
            return null;
        }
        return text.length() > ERROR_MAX ? text.substring(0, ERROR_MAX) : text;
    }
}
